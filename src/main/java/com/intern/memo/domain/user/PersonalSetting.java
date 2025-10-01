package com.intern.memo.domain.user;


import com.intern.memo.domain.memo.ShareRangeType;
import com.intern.memo.domain.setting.NotificationSetting;
import com.intern.memo.domain.tag.TagDeletionMemoHandlingType;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.ToString;

@Getter
@ToString
@NoArgsConstructor
@AllArgsConstructor
public class PersonalSetting {
    private ShareRangeType defaultSharedRange;
    private TagDeletionMemoHandlingType defaultTagDeletionMemoHandling;
    private NotificationSetting personalNotificationSetting;

    //개인 설정 검증
    public void validateDefaultSetting() {}

    //공유 범위 검증
    private void validateDefaultSharedRangeType() {}

    //태그삭제시 메모 처리 방법 검증
    private void validateDefaultTagDeletionMemoHandlingType() {}
}