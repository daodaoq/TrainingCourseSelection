package cn.xuetu.assistant.application;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import cn.xuetu.assistant.application.impl.AssistantFacadeImpl;
import cn.xuetu.assistant.dto.ActionConfirmationRequest;
import cn.xuetu.assistant.service.ActionRegistry;
import cn.xuetu.assistant.service.AssistantService;
import cn.xuetu.assistant.service.ConversationService;
import cn.xuetu.common.exception.ApiException;
import java.util.Map;
import org.junit.jupiter.api.Test;

class AssistantFacadeTest {
    private final ActionRegistry actions = mock(ActionRegistry.class);
    private final ConversationService conversations = mock(ConversationService.class);
    private final AssistantFacade facade =
            new AssistantFacadeImpl(mock(AssistantService.class), conversations, actions);

    @Test
    void foreignConversationCannotConsumeOperationCard() {
        when(conversations.detail(1L, 8L)).thenThrow(ApiException.missing("会话不存在"));
        assertThrows(
                ApiException.class,
                () -> facade.confirm(1L, new ActionConfirmationRequest("test-token", 8L)));
        verifyNoInteractions(actions);
    }

    @Test
    void confirmedBusinessOperationRemainsSuccessfulWhenHistoryWriteFails() {
        var payload = Map.of("status", "PAID");
        when(actions.confirm(1L, "test-token")).thenReturn(payload);
        doThrow(new IllegalStateException("history unavailable"))
                .when(conversations)
                .recordConfirmation(eq(1L), eq(8L), anyString());
        var result = facade.confirm(1L, new ActionConfirmationRequest("test-token", 8L));
        assertEquals(payload, result.result());
        assertFalse(result.historyRecorded());
        verify(actions).confirm(1L, "test-token");
    }
}
