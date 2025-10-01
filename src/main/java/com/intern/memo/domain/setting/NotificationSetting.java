package com.intern.memo.domain.setting;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.ToString;
@Getter
@ToString
@NoArgsConstructor
@AllArgsConstructor
public class NotificationSetting {
    private Boolean isMentionNotificationEnabled;
    private Boolean isReplyNotificationEnabled;
    private Boolean isReactionNotificationEnabled;
}
