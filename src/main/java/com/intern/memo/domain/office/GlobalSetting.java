package com.intern.memo.domain.office;

import com.intern.memo.domain.setting.NotificationSetting;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.ToString;

@Getter
@ToString
@NoArgsConstructor
@AllArgsConstructor
public class GlobalSetting {
    private Long memoLengthLimit;
    private Long replyDepthLimit;
    private Long fileSizeLimit;
    private Boolean isReplyEnabled;
    private NotificationSetting defaultNotificationSetting;

    //글로벌 설정 검증
    public void validateDefaultSetting() {}

    //메모 제한 범위 검증
    private void validateMemoLengthLimitRange() {}

    //리플 제한 범위 검증
    private void validateReplyDepthLimitRange() {}

    //파일 사이즈 제한 범위 검증
    private void validateFileSizeLimitRange() {}
}