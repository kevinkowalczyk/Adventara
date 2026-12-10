package io.github.kevinkowalczyk.adventara.quest.rewards.application.service;

import io.github.kevinkowalczyk.adventara.quest.rewards.application.port.outbound.RewardItemDefinitionSource;
import io.github.kevinkowalczyk.adventara.quest.rewards.application.port.inbound.RewardItemCatalogQuery;
import io.github.kevinkowalczyk.adventara.quest.rewards.domain.RewardItem;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class RewardItemCatalogQueryService implements RewardItemCatalogQuery {

    private final RewardItemDefinitionSource definitions;

    @Override
    public Optional<RewardItem> find(String id) {
        Objects.requireNonNull(id, "id");
        return Optional.ofNullable(definitions.getAll().get(RewardItem.normalizeId(id)));
    }

    @Override
    public Set<String> ids() {
        return definitions.getAll().keySet();
    }
}
