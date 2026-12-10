package net.seraphina.ninecun_lingtai.api.scroll;

import java.util.List;

public record BambooScrollDefinition(BambooScrollEntry entry, List<String> slips) {
    public BambooScrollDefinition {
        slips = List.copyOf(slips);
        if (entry.slipCount() != slips.size()) {
            throw new IllegalArgumentException("Bamboo scroll slip count does not match its content");
        }
    }
}
