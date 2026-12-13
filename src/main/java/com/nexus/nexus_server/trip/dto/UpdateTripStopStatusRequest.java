package com.nexus.nexus_server.trip.dto;


import com.nexus.nexus_server.trip.enums.TripStopStatus;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;


import java.time.OffsetDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor

public class UpdateTripStopStatusRequest {

   private OffsetDateTime actualArrivalAt;
   private OffsetDateTime completedAt;
   private String failureReason;
   private TripStopStatus status;

}
