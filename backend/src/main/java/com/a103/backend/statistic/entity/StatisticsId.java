package com.a103.backend.statistic.entity;

import java.io.Serializable;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
public class StatisticsId implements Serializable {

    private String statDay;
    private Integer regionId;
}