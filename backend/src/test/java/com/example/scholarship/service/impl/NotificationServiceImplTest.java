package com.example.scholarship.service.impl;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.example.scholarship.common.BizException;
import com.example.scholarship.common.Roles;
import com.example.scholarship.common.UserContext;
import com.example.scholarship.dto.NotificationVO;
import com.example.scholarship.entity.Notification;
import com.example.scholarship.mapper.NotificationMapper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class NotificationServiceImplTest {

    @Mock
    private NotificationMapper notificationMapper;

    private NotificationServiceImpl service;

    @BeforeEach
    void setUp() {
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(new MybatisConfiguration(), "");
        TableInfoHelper.initTableInfo(assistant, Notification.class);
        service = new NotificationServiceImpl(notificationMapper);
        UserContext.set(new UserContext.LoginUser(10L, "student", "学生", Roles.STUDENT));
    }

    @AfterEach
    void tearDown() {
        UserContext.clear();
    }

    @Test
    void sendInsertsUnreadNotification() {
        service.send(10L, "TEST", "标题", "内容", "APPLICATION", 1L);

        org.mockito.ArgumentCaptor<Notification> captor = org.mockito.ArgumentCaptor.forClass(Notification.class);
        verify(notificationMapper).insert(captor.capture());
        Notification saved = captor.getValue();
        assertThat(saved.getUserId()).isEqualTo(10L);
        assertThat(saved.getReadFlag()).isZero();
        assertThat(saved.getTitle()).isEqualTo("标题");
        assertThat(saved.getBizType()).isEqualTo("APPLICATION");
    }

    @Test
    void sendFailureIsSwallowed() {
        when(notificationMapper.insert(any())).thenThrow(new RuntimeException("db down"));

        service.send(10L, "TEST", "标题", "内容", "APPLICATION", 1L);
        service.sendToUsers(List.of(10L, 11L, 10L), "TEST", "标题", "内容", "APPLICATION", 1L);

        verify(notificationMapper, times(3)).insert(any());
    }

    @Test
    void sendToUsersDeduplicatesRecipients() {
        service.sendToUsers(java.util.Arrays.asList(10L, 11L, 10L, null), "TEST", "标题", "内容", "NOTICE", 2L);

        verify(notificationMapper, times(2)).insert(any());
    }

    @Test
    void listMineReturnsCurrentUsersNotifications() {
        Notification item = notification(5L, 10L, 0);
        when(notificationMapper.selectList(any())).thenReturn(List.of(item));

        List<NotificationVO> list = service.listMine(false);

        assertThat(list).hasSize(1);
        assertThat(list.get(0).getId()).isEqualTo(5L);
        assertThat(list.get(0).getReadFlag()).isZero();
    }

    @Test
    void unreadCountReturnsZeroWhenNull() {
        when(notificationMapper.selectCount(any())).thenReturn(null);
        assertThat(service.unreadCount()).isZero();
        when(notificationMapper.selectCount(any())).thenReturn(3L);
        assertThat(service.unreadCount()).isEqualTo(3L);
    }

    @Test
    void markReadOnlyAllowsOwnNotification() {
        when(notificationMapper.selectById(5L)).thenReturn(notification(5L, 10L, 0), notification(5L, 10L, 1));

        NotificationVO result = service.markRead(5L);

        assertThat(result.getReadFlag()).isEqualTo(1);
        verify(notificationMapper).update(any(), any());
    }

    @Test
    void markReadRejectsOtherUsersNotification() {
        when(notificationMapper.selectById(5L)).thenReturn(notification(5L, 11L, 0));

        assertThatThrownBy(() -> service.markRead(5L))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("无权操作该通知");
    }

    @Test
    void markReadRejectsMissingNotification() {
        when(notificationMapper.selectById(99L)).thenReturn(null);

        assertThatThrownBy(() -> service.markRead(99L))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("通知不存在");
    }

    @Test
    void markAllReadUpdatesOwnUnreadOnly() {
        when(notificationMapper.update(any(), any())).thenReturn(4);

        int updated = service.markAllRead();

        assertThat(updated).isEqualTo(4);
        verify(notificationMapper).update(any(), any());
    }

    @Test
    void requireLoginWhenNoUserContext() {
        UserContext.clear();
        assertThatThrownBy(() -> service.listMine(false))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("未登录");
    }

    private static Notification notification(Long id, Long userId, int readFlag) {
        Notification n = new Notification();
        n.setId(id);
        n.setUserId(userId);
        n.setType("TEST");
        n.setTitle("标题");
        n.setContent("内容");
        n.setReadFlag(readFlag);
        n.setCreatedAt(LocalDateTime.now());
        return n;
    }
}
