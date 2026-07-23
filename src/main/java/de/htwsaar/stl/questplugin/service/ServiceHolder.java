package de.htwsaar.stl.questplugin.service;

import de.htwsaar.stl.questplugin.service.quest.QuestService;
import de.htwsaar.stl.questplugin.service.status.QuestStatusService;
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
