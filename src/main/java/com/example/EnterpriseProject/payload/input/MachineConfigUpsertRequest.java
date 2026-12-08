package com.example.EnterpriseProject.payload.input;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MachineConfigUpsertRequest {

    @Size(max = 100)
    private String customer;

    @Size(max = 150)
    private String factory;

    @Size(max = 50)
    private String floor;

    @Size(max = 100)
    private String productName;

    @Size(max = 55)
    private String productType;

    @Size(max = 100)
    private String lineName;

    @Size(max = 100)
    private String groupName;

    private Integer step;

    @NotBlank(message = "Machine name is required")
    @Size(max = 100)
    private String machineName;

    @NotBlank(message = "Station IP is required")
    @Size(max = 45)
    private String stationIp;

    @NotBlank(message = "Host name is required")
    @Size(max = 150)
    private String hostName;

    @Size(max = 500)
    private String description;

    @Builder.Default
    private Boolean isActive = true;

    @Builder.Default
    private Boolean isAutoLine = false;

    @Builder.Default
    private Boolean isSfcPreCheck = false;

    @Builder.Default
    private Boolean isSfcStation = false;

    @Builder.Default
    private Boolean sendSfcOnPassOnly = false;

    @Builder.Default
    private Boolean allowFailPassThrough = false;
}

