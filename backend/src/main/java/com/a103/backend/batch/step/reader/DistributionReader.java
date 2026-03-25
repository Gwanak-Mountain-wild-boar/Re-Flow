package com.a103.backend.batch.step.reader;

import com.a103.backend.region.entity.Region;
import com.a103.backend.region.repository.RegionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.batch.item.ItemReader;
import org.springframework.batch.item.support.ListItemReader;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class DistributionReader {

    private final RegionRepository regionRepository;

    public ItemReader<Region> reader() {
        List<Region> regions = regionRepository.findAll();
        return new ListItemReader<>(regions);
    }
}
