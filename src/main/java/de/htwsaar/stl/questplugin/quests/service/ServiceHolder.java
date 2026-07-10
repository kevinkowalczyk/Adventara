package de.htwsaar.stl.questplugin.quests.service;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@Getter
@RequiredArgsConstructor
public class ServiceHolder {

    private final QuestService questService;
    private final QuestStatusService questStatusService;
}
