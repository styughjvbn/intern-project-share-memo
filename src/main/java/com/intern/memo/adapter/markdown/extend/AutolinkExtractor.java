package com.intern.memo.adapter.markdown.extend;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * GitHub Flavored Markdown(GFM) 규칙에 따라, 자동 감지 가능한 링크(Autolink)를 추출
 */
public class AutolinkExtractor {
    // 도메인 부분: 영숫자, 하이픈, 밑줄 허용. 점 필요. `-`나 `_`로 끝나는 경우도 일단 포함.
    private final String DOMAIN_CANDIDATE_REGEX = "(?:[\\w-]+\\.)+[\\w-]+";

    // 모든 후보 정규식은 일관성을 위해 동일한 넓은 범위의 도메인 패턴 사용
    private final String EMAIL_CANDIDATE_REGEX = "[\\w.+-]+@" + DOMAIN_CANDIDATE_REGEX;
    private final String MAILTO_PREFIX = "mailto:";
    private final String HTTP_PREFIX = "http://";
    private final String MAILTO_CANDIDATE_REGEX = MAILTO_PREFIX + EMAIL_CANDIDATE_REGEX;
    private final String WWW_CANDIDATE_REGEX = "www\\." + DOMAIN_CANDIDATE_REGEX + "[^\\s<]*";
    private final String HTTP_CANDIDATE_REGEX = "https?://" + DOMAIN_CANDIDATE_REGEX + "[^\\s<]*";

    private final Pattern VALID_EMAIL_REGEX =
            Pattern.compile("^[a-zA-Z0-9.!#$%&'*+/=?^_`{|}~-]+@[a-zA-Z0-9](?:[a-zA-Z0-9-]{0,61}[a-zA-Z0-9])?(?:\\.[a-zA-Z0-9](?:[a-zA-Z0-9-]{0,61}[a-zA-Z0-9])?)*$");

    // 1단계 패턴: 명시적 프로토콜 우선 탐색
    // 그룹 1: mailto
    private final Pattern PREFIX_PATTERN = Pattern.compile(
            "(" + MAILTO_CANDIDATE_REGEX + ")",
            Pattern.CASE_INSENSITIVE
    );

    // 2단계 패턴: 나머지 텍스트에서 다른 Autolink 탐색
    // 그룹 1: http, 그룹 2: www, 그룹 3: email 후보
    private final Pattern OTHER_AUTOLINK_PATTERN = Pattern.compile(
            "(" + HTTP_CANDIDATE_REGEX + ")|(" + WWW_CANDIDATE_REGEX + ")|(" + EMAIL_CANDIDATE_REGEX + ")",
            Pattern.CASE_INSENSITIVE
    );

    // GFM 명세: www/http 링크 앞에 허용되는 문자
    private final String PRECEDING_CHARS_ALLOWED = " \t\n\r\f*~_(";
    // GFM 명세: URL 경로 유효성 검사 시 제외할 후행 구두점
    private final String TRAILING_PUNCTUATION_FOR_URL = "?!.,:*_~";
    // 이메일 기반 링크 후행 구두점 (URL보다 넓게 '/' 포함 가능성 고려)
    private final String TRAILING_PUNCTUATION_FOR_EMAIL = "?!.,:*_~/";

    /**
     * GFM 규칙에 따라 유효성이 검증된 링크 정보를 저장하는 레코드입니다.
     * Comparable 인터페이스를 구현하여 시작 인덱스 기준으로 기본 정렬을 지원합니다.
     *
     * @param start 링크의 원본 리터럴 내 시작 인덱스
     * @param end   유효성 검사 후 링크의 원본 리터럴 내 끝 인덱스
     * @param text  유효성 검사 후 최종 링크 텍스트
     * @param href  최종 href 값
     */
    public record ValidatedLinkInfo(int start, int end, String text,
                                     String href) implements Comparable<ValidatedLinkInfo> {
        @Override
        public int compareTo(ValidatedLinkInfo other) {
            return Integer.compare(this.start, other.start);
        }
    }

    /**
     * 링크가 포함된 텍스트에서 자동 감지 가능한 링크(Autolink) 후보를 추출하고,
     * 유효성 검사를 거쳐 최종적으로 링크 정보 객체 목록을 반환합니다.
     */
    public List<ValidatedLinkInfo> extract(String textWithLinks) {
        // 1단계: 접두사 링크(mailto:, xmpp:) 처리
        List<ValidatedLinkInfo> prefixLinks = findPrefixLinks(textWithLinks);
        List<ValidatedLinkInfo> finalLinks = new ArrayList<>(prefixLinks);

        // 2단계: 나머지 영역에서 다른 Autolink 처리
        findOtherAutolinks(textWithLinks, prefixLinks, finalLinks);
        
        return finalLinks;
    }

    /**
     * 1단계: mailto: 링크 후보를 찾아 유효성을 검사합니다.
     */
    private List<ValidatedLinkInfo> findPrefixLinks(String literal) {
        List<ValidatedLinkInfo> prefixLinks = new ArrayList<>();
        Matcher matcher = PREFIX_PATTERN.matcher(literal);

        while (matcher.find()) {
            ValidatedLinkInfo validatedInfo = null;
            String mailto;

            if ((mailto = matcher.group(1)) != null) { // mailto: 후보
                validatedInfo = validateMailtoLink(mailto, matcher.start(1));
            }

            if (validatedInfo != null) {
                prefixLinks.add(validatedInfo);
            }
        }
        return prefixLinks;
    }

    /**
     * 2단계: 접두사 링크에 의해 점유되지 않은 텍스트 영역에서 www, http, email 링크를 찾습니다.
     */
    private void findOtherAutolinks(String literal, List<ValidatedLinkInfo> prefixLinks, List<ValidatedLinkInfo> finalLinks) {
        int lastIndex = 0;
        Matcher matcher = OTHER_AUTOLINK_PATTERN.matcher(literal);
        List<ValidatedLinkInfo> segmentLinks = new ArrayList<>();

        // 세그먼트 처리 함수 정의
        BiConsumer<Integer, Integer> processSegment = (segmentStart, segmentEnd) -> {
            if (segmentStart >= segmentEnd) return;

            matcher.region(segmentStart, segmentEnd); // 현재 세그먼트로 탐색 범위 제한
            while (matcher.find()) {
                ValidatedLinkInfo validatedInfo = null;
                int matchStartInLiteral = matcher.start(); // 원본 리터럴 기준 시작 인덱스

                boolean invalidStartCondition = matchStartInLiteral > 0
                        && PRECEDING_CHARS_ALLOWED.indexOf(literal.charAt(matchStartInLiteral - 1)) == -1; // 자동링크 시작 조건 검사

                if (matcher.group(1) != null && !invalidStartCondition) { // HTTP 후보
                    validatedInfo = validateHttpWwwLink(matcher.group(1), matchStartInLiteral, true);
                } else if (matcher.group(2) != null && !invalidStartCondition) { // WWW 후보
                    validatedInfo = validateHttpWwwLink(matcher.group(2), matchStartInLiteral, false);
                } else if (matcher.group(3) != null) { // EMAIL 후보
                    validatedInfo = validateEmailLink(matcher.group(3), matchStartInLiteral);
                }

                if (validatedInfo != null) {
                    segmentLinks.add(validatedInfo);
                }
            }
            matcher.region(0, literal.length()); // 다음 탐색을 위해 범위 리셋
        };

        // 세그먼트 처리를 위해 정렬
        Collections.sort(prefixLinks);
        // 각 세그먼트 처리 실행
        for (ValidatedLinkInfo prefixLink : prefixLinks) {
            processSegment.accept(lastIndex, prefixLink.start);
            lastIndex = prefixLink.end;
        }
        processSegment.accept(lastIndex, literal.length()); // 마지막 세그먼트 처리

        // 이 단계에서 찾은 유효 링크들을 최종 리스트에 추가
        finalLinks.addAll(segmentLinks);
    }

    /**
     * mailto:EMAIL 형식 후보를 검증합니다.
     * 'mailto:' 프리픽스를 제거하고 이메일 유효성을 검사하며, 후행 마침표 및 이메일 관련 구두점을 처리합니다.
     *
     * @param candidate   검증할 'mailto:' 링크 후보 문자열
     * @param startOffset 후보 문자열의 시작 위치
     * @return ValidatedLinkInfo
     */
    private ValidatedLinkInfo validateMailtoLink(String candidate, int startOffset) {
        StringBuilder linkTextBuilder = new StringBuilder(candidate);
        //mailto: 프리픽스 제거
        linkTextBuilder.delete(0, MAILTO_PREFIX.length());

        // 후행 마침표 처리
        if (linkTextBuilder.charAt(linkTextBuilder.length() - 1) == '.') {
            linkTextBuilder.deleteCharAt(linkTextBuilder.length() - 1);
        }

        if (!(VALID_EMAIL_REGEX.matcher(linkTextBuilder).matches())) return null;

        // 후행 구두점 제거 (이메일용)
        trimTrailingPunctuation(linkTextBuilder, TRAILING_PUNCTUATION_FOR_EMAIL);
        linkTextBuilder.insert(0, MAILTO_PREFIX);

        String linkText = linkTextBuilder.toString();
        return new ValidatedLinkInfo(startOffset, startOffset + linkText.length(), linkText, linkText);
    }

    /**
     * HTTP 또는 WWW로 시작하는 링크 형식 후보를 검증합니다.
     * 후행 구두점, 불일치하는 괄호, 잘못된 HTML 엔티티, '<' 이후의 문자를 정리합니다.
     *
     * @param candidate   검증할 링크 후보 문자열
     * @param startOffset 후보 문자열의 시작 위치
     * @param hasScheme   이미 'http' 스킴을 가지고 있는지 여부
     * @return ValidatedLinkInfo
     */
    private ValidatedLinkInfo validateHttpWwwLink(String candidate, int startOffset, boolean hasScheme) {
        StringBuilder potentialLinkBuilder = new StringBuilder(candidate);

        // 후행 구두점 제거 (URL용)
        trimTrailingPunctuation(potentialLinkBuilder, TRAILING_PUNCTUATION_FOR_URL);
        // 괄호 쌍이 맞지 않는 경우 후행 닫는 괄호 제거
        removeUnmatchedTrailingParentheses(potentialLinkBuilder);
        // 유효하지 않은 HTML 엔티티처럼 보이는 후행 세미콜론 제거
        removeInvalidTrailingSemicolon(potentialLinkBuilder);
        // '<' 이후의 모든 문자 제거
        removeCharactersAfterLessThan(potentialLinkBuilder);

        String linkText = potentialLinkBuilder.toString();
        String href = hasScheme ? linkText : HTTP_PREFIX + linkText;

        return new ValidatedLinkInfo(startOffset, startOffset + linkText.length(), linkText, href);
    }

    /**
     * 유효한 이메일 주소 형식 후보를 검증합니다.
     * 유효성 검사를 수행하고, 후행 이메일 관련 구두점을 제거합니다.
     *
     * @param candidate   검증할 이메일 주소 후보 문자열
     * @param startOffset 후보 문자열의 시작 위치
     * @return ValidatedLinkInfo
     */
    private ValidatedLinkInfo validateEmailLink(String candidate, int startOffset) {
        StringBuilder emailBuilder = new StringBuilder(candidate);
        if (!(VALID_EMAIL_REGEX.matcher(emailBuilder).matches())) return null;

        // 후행 구두점 제거 (이메일용)
        trimTrailingPunctuation(emailBuilder, TRAILING_PUNCTUATION_FOR_EMAIL);

        String email = emailBuilder.toString();
        String href = MAILTO_PREFIX + email;
        return new ValidatedLinkInfo(startOffset, startOffset + email.length(), email, href);
    }

    private void trimTrailingPunctuation(StringBuilder input, String punctuationChars) {
        while (!input.isEmpty()) {
            char lastChar = input.charAt(input.length() - 1);
            // 필수 구조 문자('@', ':', '/')는 제거하지 않도록 함
            if (lastChar == '@' || lastChar == ':' || lastChar == '/') {
                break;
            }
            if (punctuationChars.indexOf(lastChar) != -1) {
                input.deleteCharAt(input.length() - 1);
            } else {
                break;
            }
        }
    }

    private void removeUnmatchedTrailingParentheses(StringBuilder sb) {
        int openParens = 0;
        int closeParens = 0;
        for (int i = 0; i < sb.length(); i++) {
            char c = sb.charAt(i);
            if (c == '(') {
                openParens++;
            } else if (c == ')') {
                closeParens++;
            }
        }
        while (!sb.isEmpty() && sb.charAt(sb.length() - 1) == ')' && closeParens > openParens) {
            sb.deleteCharAt(sb.length() - 1);
            closeParens--;
        }
    }

    private void removeInvalidTrailingSemicolon(StringBuilder sb) {
        if (!sb.isEmpty() && sb.charAt(sb.length() - 1) == ';') {
            int lastAmp = sb.lastIndexOf("&");
            if (lastAmp > 0 && (sb.length() - lastAmp) > 2) {
                boolean validEntity = true;
                for (int i = lastAmp + 1; i < sb.length() - 1; i++) {
                    char c = sb.charAt(i);
                    if (!(('a' <= c && c <= 'z') || ('A' <= c && c <= 'Z') || ('0' <= c && c <= '9'))) {
                        validEntity = false;
                        break;
                    }
                }
                if (validEntity) {
                    sb.delete(lastAmp, sb.length());
                }
            }
        }
    }

    private void removeCharactersAfterLessThan(StringBuilder sb) {
        int ltIndex = sb.indexOf("<");
        if (ltIndex != -1) {
            sb.delete(ltIndex, sb.length());
        }
    }
}
