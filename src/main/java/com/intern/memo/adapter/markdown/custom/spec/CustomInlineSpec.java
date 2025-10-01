package com.intern.memo.adapter.markdown.custom.spec;


import com.intern.memo.adapter.markdown.common.PositionInRawText;
import com.intern.memo.adapter.markdown.common.Punctuation;
import com.intern.memo.adapter.markdown.common.StringValidateUtil;
import com.intern.memo.adapter.markdown.custom.spec.span.CustomInlineSpan;
import lombok.Getter;

@Getter
public abstract class CustomInlineSpec<T extends CustomInlineSpan> {
    /**
     * 연결 해제된 (더 이상 특정 대상과 연결되지 않는) 메타 정보 위치를 나타내는 자리 표시자 구두점입니다.
     * RawText 내에서 해당 값이 메타 정보로 사용되면, 이 커스텀 인라인 문법이 더 이상 유효한 연결을 가지지 않음을 의미합니다.
     */
    public static final Punctuation META_INFO_PLACEHOLDER_FOR_UNLINKED = Punctuation.MINUS;
    final Punctuation trigger;
    final Punctuation labelOpener;
    final Punctuation labelCloser;
    final Punctuation metaInfoOpener;
    final Punctuation metaInfoCloser;

    CustomInlineSpec(Punctuation trigger, Punctuation labelOpener, Punctuation labelCloser, Punctuation metaInfoOpener, Punctuation metaInfoCloser) {
        this.trigger = trigger;
        this.labelOpener = labelOpener;
        this.labelCloser = labelCloser;
        this.metaInfoOpener = metaInfoOpener;
        this.metaInfoCloser = metaInfoCloser;
    }

    boolean isUnlinked(String metaInfo) {
        if (StringValidateUtil.isEmpty(metaInfo) || metaInfo.length() != 1) {
            return false;
        }
        return META_INFO_PLACEHOLDER_FOR_UNLINKED.equalSymbol(metaInfo.charAt(0));
    }

    public boolean isLabelAreaStart(char c) {
        return labelOpener.equalSymbol(c);
    }

    public boolean isLabelAreaEnd(char c) {
        return labelCloser.equalSymbol(c);
    }

    public boolean isMetaInfoStart(char c) {
        return metaInfoOpener.equalSymbol(c);
    }

    public boolean isMetaInfoEnd(char c) {
        return metaInfoCloser.equalSymbol(c);
    }

    public abstract T createNode(String label, String metaInfo, PositionInRawText positionInRawText);
}