package com.nexus.nexus_server.warehouse.service;
import com.nexus.nexus_server.security.CustomUserDetails;
import com.nexus.nexus_server.warehouse.dto.CreateWarehouseAllocationRequest;
import com.nexus.nexus_server.warehouse.dto.PickupConfirmationRequest;


import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.util.*;

@Service
public class WarehouseFlowService {
 private final JdbcTemplate jdbc;
 public WarehouseFlowService(JdbcTemplate jdbc){this.jdbc=jdbc;}

 public List<Map<String,Object>> getHandovers(CustomUserDetails user){
  UUID wh=warehouseAdminId(user.getUserId());
  return jdbc.queryForList("""
   SELECT h.handover_id,h.handover_reference,h.report_id,h.warehouse_id,h.handed_over_by,
   h.received_by,h.status,h.sent_at,h.received_at,h.created_at,
   COALESCE(jsonb_agg(jsonb_build_object('handoverItemId',hi.handover_item_id,
   'orderItemId',hi.order_item_id,'quantity',hi.quantity)) FILTER(WHERE hi.handover_item_id IS NOT NULL),'[]'::jsonb) items
   FROM warehouse_handover h LEFT JOIN warehouse_handover_item hi ON hi.handover_id=h.handover_id
   WHERE h.warehouse_id=? AND h.status IN('SENT','RECEIVED')
   GROUP BY h.handover_id ORDER BY h.sent_at DESC NULLS LAST,h.created_at DESC
   """,wh);
 }

 @Transactional
 public Map<String,Object> receiveHandover(UUID id,CustomUserDetails user){
  UUID wh=warehouseAdminId(user.getUserId());
  int n=jdbc.update("UPDATE warehouse_handover SET status='RECEIVED',received_by=?,received_at=now() WHERE handover_id=? AND warehouse_id=? AND status='SENT'",user.getUserId(),id,wh);
  if(n==0){
   Integer c=jdbc.queryForObject("SELECT count(*) FROM warehouse_handover WHERE handover_id=? AND warehouse_id=?",Integer.class,id,wh);
   if(c==null||c==0)throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Handover not found for this warehouse");
   throw new ResponseStatusException(HttpStatus.CONFLICT,"Only SENT handovers can be received");
  }
  return jdbc.queryForMap("SELECT handover_id,handover_reference,status,received_by,received_at FROM warehouse_handover WHERE handover_id=?",id);
 }

 @Transactional
 public Map<String,Object> createAllocation(CreateWarehouseAllocationRequest r,CustomUserDetails user){
  UUID wh=warehouseAdminId(user.getUserId());
  Integer ok=jdbc.queryForObject("SELECT count(*) FROM dispatch_schedule ds JOIN warehouse_handover h ON h.handover_id=ds.handover_id WHERE ds.schedule_id=? AND ds.warehouse_id=? AND h.status='RECEIVED'",Integer.class,r.scheduleId(),wh);
  if(ok==null||ok==0)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Schedule must belong to your warehouse and its handover must be RECEIVED");
  ok=jdbc.queryForObject("SELECT count(*) FROM agency_order WHERE order_id=? AND agency_id=? AND status IN('CONFIRMED','HANDED_OVER')",Integer.class,r.orderId(),r.agencyId());
  if(ok==null||ok==0)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Order and agency do not match or order is not ready for allocation");
  ok=jdbc.queryForObject("SELECT count(*) FROM dispatch_allocation WHERE order_id=?",Integer.class,r.orderId());
  if(ok!=null&&ok>0)throw new ResponseStatusException(HttpStatus.CONFLICT,"An allocation already exists for this order");
  UUID allocation=UUID.randomUUID();
  jdbc.update("INSERT INTO dispatch_allocation(dispatch_allocation_id,schedule_id,order_id,agency_id,pickup_scheduled_at,loading_bay,status,notes) VALUES(?,?,?,?,?,?,'PENDING',?)",allocation,r.scheduleId(),r.orderId(),r.agencyId(),r.pickupScheduledAt(),r.loadingBay(),r.notes());
  for(var line:r.items()){
   ok = jdbc.queryForObject("""
        SELECT COUNT(*)
        FROM agency_order_item aoi
        JOIN warehouse_handover_item hi
            ON hi.order_item_id = aoi.order_item_id
        JOIN dispatch_schedule ds
            ON ds.handover_id = hi.handover_id
        WHERE aoi.order_item_id = ?
          AND aoi.order_id = ?
          AND aoi.requested_qty >= ?
          AND hi.quantity >= ?
          AND ds.schedule_id = ?
        """,
        Integer.class,
        line.orderItemId(),
        r.orderId(),
        line.allocatedQty(),
        line.allocatedQty(),
        r.scheduleId());
                 
    
   if(ok==null||ok==0)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Allocation item is not part of this order or exceeds requested quantity");
   jdbc.update("INSERT INTO dispatch_allocation_item(allocation_item_id,dispatch_allocation_id,order_item_id,allocated_qty) VALUES(?,?,?,?)",UUID.randomUUID(),allocation,line.orderItemId(),line.allocatedQty());
   jdbc.update("UPDATE agency_order_item SET allocated_qty=? WHERE order_item_id=?",line.allocatedQty(),line.orderItemId());
  }
  return jdbc.queryForMap("SELECT dispatch_allocation_id,schedule_id,order_id,agency_id,pickup_scheduled_at,loading_bay,status,notes,created_at FROM dispatch_allocation WHERE dispatch_allocation_id=?",allocation);
 }

 public List<Map<String,Object>> getAgencyAllocations(CustomUserDetails user){
  UUID agency=jdbc.query("SELECT agency_id FROM agency_manager WHERE user_id=?",rs->rs.next()?rs.getObject(1,UUID.class):null,user.getUserId());
  if(agency==null)throw new ResponseStatusException(HttpStatus.FORBIDDEN,"No agency is assigned to this user");
  return jdbc.queryForList("""
   SELECT da.dispatch_allocation_id,da.schedule_id,da.order_id,da.agency_id,da.pickup_scheduled_at,da.loading_bay,
   da.status,da.notes,da.created_at,
   COALESCE(jsonb_agg(jsonb_build_object('allocationItemId',dai.allocation_item_id,'orderItemId',dai.order_item_id,
   'productId',aoi.product_id,'allocatedQty',dai.allocated_qty,'loadedQty',dai.loaded_qty,'receivedQty',dai.received_qty))
   FILTER(WHERE dai.allocation_item_id IS NOT NULL),'[]'::jsonb) items
   FROM dispatch_allocation da LEFT JOIN dispatch_allocation_item dai ON dai.dispatch_allocation_id=da.dispatch_allocation_id
   LEFT JOIN agency_order_item aoi ON aoi.order_item_id=dai.order_item_id
   WHERE da.agency_id=? GROUP BY da.dispatch_allocation_id ORDER BY da.created_at DESC
   """,agency);
 }

 @Transactional
 public Map<String,Object> confirmPickup(UUID tripId,PickupConfirmationRequest r,CustomUserDetails user){
  UUID wh=warehouseSupervisorId(user.getUserId());
  Map<String,Object> trip;
  try{trip=jdbc.queryForMap("SELECT st.shipment_trip_id,st.status FROM shipment_trip st JOIN dispatch_allocation da ON da.dispatch_allocation_id=st.dispatch_allocation_id JOIN dispatch_schedule ds ON ds.schedule_id=da.schedule_id WHERE st.shipment_trip_id=? AND ds.warehouse_id=?",tripId,wh);}
  catch(org.springframework.dao.EmptyResultDataAccessException e){throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Shipment trip not found for this warehouse");}
  if(!"LOADED".equals(String.valueOf(trip.get("status"))))throw new ResponseStatusException(HttpStatus.CONFLICT,"Pickup can only be confirmed after the trip is LOADED");
  Integer duplicate=jdbc.queryForObject("SELECT count(*) FROM pickup_confirmation WHERE shipment_trip_id=?",Integer.class,tripId);
  if(duplicate!=null&&duplicate>0)throw new ResponseStatusException(HttpStatus.CONFLICT,"Pickup has already been confirmed");
  jdbc.update("INSERT INTO pickup_confirmation(pickup_confirmation_id,shipment_trip_id,confirmed_by,signature_url,remarks) VALUES(?,?,?,?,?)",UUID.randomUUID(),tripId,user.getUserId(),r.signatureUrl(),r.remarks());
  jdbc.update("UPDATE shipment_trip SET status='IN_TRANSIT',picked_up_at=now(),updated_at=now() WHERE shipment_trip_id=?",tripId);
  return jdbc.queryForMap("SELECT pickup_confirmation_id,shipment_trip_id,confirmed_by,confirmed_at,signature_url,remarks FROM pickup_confirmation WHERE shipment_trip_id=?",tripId);
 }
 private UUID warehouseAdminId(UUID id){UUID v=jdbc.query("SELECT warehouse_id FROM warehouse_admin WHERE user_id=?",rs->rs.next()?rs.getObject(1,UUID.class):null,id);if(v==null)throw new ResponseStatusException(HttpStatus.FORBIDDEN,"No warehouse assignment found for this admin");return v;}
 private UUID warehouseSupervisorId(UUID id){UUID v=jdbc.query("SELECT warehouse_id FROM warehouse_supervisor WHERE user_id=?",rs->rs.next()?rs.getObject(1,UUID.class):null,id);if(v==null)throw new ResponseStatusException(HttpStatus.FORBIDDEN,"No warehouse assignment found for this supervisor");return v;}
}
