package org.magasbook.user.kafka.listener;

import lombok.RequiredArgsConstructor;
import org.magasbook.user.dto.kafka.AccountRegisteredEvent;
import org.magasbook.user.service.UserService;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

@Component
@RequiredArgsConstructor
public class AccountRegisteredListener {
    private final ObjectMapper objectMapper;
    private final UserService userService;

    @KafkaListener(topics = "#{@accountRegisteredTopic.name()}")
    public void onAccountRegistered(String payload) {
        var event = objectMapper.readValue(payload, AccountRegisteredEvent.class);
        userService.createProfileDraft(event.accountId());
    }
}
