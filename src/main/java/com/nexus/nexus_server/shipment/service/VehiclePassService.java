package com.nexus.nexus_server.shipment.service;


import java.util.UUID;
import com.nexus.nexus_server.common.util.AppTime;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import com.nexus.nexus_server.shipment.entity.ShipmentTrip;
import com.nexus.nexus_server.shipment.entity.VehiclePass;
import com.nexus.nexus_server.shipment.enums.VehiclePassStatus;
import com.nexus.nexus_server.shipment.repository.VehiclePassRepository;
import com.nexus.nexus_server.warehouse.entity.DispatchAllocation;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.format.DateTimeFormatter;

@Service
public class VehiclePassService {


    private static final String PASS_NUMBER_PREFIX = "VP-";
    private static final DateTimeFormatter PASS_NUMBER_DATE = DateTimeFormatter.ofPattern("yyyyMMdd");
    private static final int PASS_NUMBER_SUFFIX_LENGTH = 6;

    private final VehiclePassRepository vehiclePassRepository;

    public VehiclePassService(VehiclePassRepository vehiclePassRepository){

        this.vehiclePassRepository = vehiclePassRepository;
    }

    @Transactional
    public VehiclePass requestPass(ShipmentTrip shipmentTrip , DispatchAllocation dispatchAllocation){

        VehiclePass pass = new VehiclePass();

            pass.setShipmentTripId(shipmentTrip.getShipmentTripId());
            pass.setAgentId(shipmentTrip.getAgentId());
            pass.setStatus(VehiclePassStatus.REQUESTED);
            pass.setPassNumber(newPassNumber());
            pass.setValidOn(resolveValidOn(shipmentTrip, dispatchAllocation));


        return vehiclePassRepository.save(pass);
    }

    /** Readable, unique pass number such as VP-20261224-4F9A2C. */

    private String newPassNumber(){
        String suffix = UUID.randomUUID().toString().replace("-","")
                .substring(0,PASS_NUMBER_SUFFIX_LENGTH).toUpperCase();

        return PASS_NUMBER_PREFIX + AppTime.today().format(PASS_NUMBER_DATE) + "-" + suffix;

    }

    /** The pickup day: the trip's time, else the warehouse's slot, else today. Never in the past. */

    private LocalDate resolveValidOn(ShipmentTrip trip, DispatchAllocation allocation) {
        OffsetDateTime pickupAt = trip.getExpectedPickupAt() != null
                ? trip.getExpectedPickupAt()
                : allocation.getPickupScheduledAt();

        LocalDate today = AppTime.today();
        if (pickupAt == null) {
            return today;
        }

        LocalDate pickupDate = AppTime.toBusinessDate(pickupAt); // This turns the date and time into Sri Lankan date
        return pickupDate.isBefore(today) ? today : pickupDate;
    }
}
