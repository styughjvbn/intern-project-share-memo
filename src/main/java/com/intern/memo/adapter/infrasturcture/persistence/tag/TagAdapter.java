package com.intern.memo.adapter.infrasturcture.persistence.tag;

import com.intern.memo.adapter.infrasturcture.persistence.association.MemoTagJpaRepository;
import com.intern.memo.adapter.infrasturcture.persistence.association.entity.MemoTagEntity;
import com.intern.memo.adapter.infrasturcture.persistence.tag.entity.TagEntity;
import com.intern.memo.application.dto.TagDetail;
import com.intern.memo.application.port.TagPort;
import com.intern.memo.common.OfficeUser;
import com.intern.memo.domain.tag.Tag;
import com.intern.memo.adapter.infrasturcture.persistence.association.entity.QMemoTagEntity;
import com.intern.memo.adapter.infrasturcture.persistence.tag.entity.QTagEntity;
import com.querydsl.core.Tuple;
import com.querydsl.jpa.impl.JPAQueryFactory;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Repository
@RequiredArgsConstructor
public class TagAdapter implements TagPort {
    private final TagJpaRepository tagJpaRepository;
    private final JPAQueryFactory queryFactory;
    private final MemoTagJpaRepository memoTagJpaRepository;

    @Override
    public Tag save(Tag tag) {
        TagEntity tagEntity = tagJpaRepository.save(TagEntity.from(tag));

        return mapToDomain(tagEntity);
    }

    @Override
    public Tag load(Long tagId) {
        TagEntity tagEntity = tagJpaRepository.findById(tagId).orElseThrow();
        return mapToDomain(tagEntity);
    }

    @Override
    public void delete(Long tagId) {
        tagJpaRepository.deleteById(tagId);
    }

    @Override
    public List<Tag> loadAll(List<Long> tagIds) {
        return tagJpaRepository.findAllById(tagIds).stream().map(this::mapToDomain).collect(Collectors.toList());
    }

    @Override
    public List<TagDetail> loadAllPersonalTagDetail(OfficeUser officeUser) { // 반환 타입 List<TagDetail>
        QTagEntity tag = QTagEntity.tagEntity;
        QMemoTagEntity memoTag = QMemoTagEntity.memoTagEntity;

        // 1. 단일 Querydsl 쿼리로 TagEntity와 memoCount 조회
        List<Tuple> results = queryFactory
                .select(
                        tag, // TagEntity 전체 선택
                        memoTag.memoId.countDistinct() // 해당 태그와 연결된 고유 memoId 개수 계산
                )
                .from(tag)
                .leftJoin(memoTag).on(memoTag.tagId.eq(tag.id)) // LEFT JOIN memo_tag mt ON mt.tag_id = t.id
                .where(tag.ownerUserNo.eq(officeUser.userNo())) // WHERE t.owner_user_no = :userNo
                .groupBy(tag.id)
                .fetch();

        // 2. 조회 결과(Tuple 리스트)를 List<TagDetail>로 변환
        return results.stream()
                .map(tuple -> {
                    TagEntity tagEntity = tuple.get(tag);
                    Long memoCount = tuple.get(1, Long.class);

                    return TagDetail.of(mapToDomain(tagEntity), (memoCount != null) ? memoCount : 0L);
                })
                .filter(Objects::nonNull) // 혹시 모를 null 제거
                .collect(Collectors.toList()); // 최종 List<TagDetail>로 수집
    }

    public List<TagDetail> loadAllTagDetailInMemos(List<Long> memoIds) {
        if (memoIds == null || memoIds.isEmpty()) {
            return Collections.emptyList();
        }

        QTagEntity tag = QTagEntity.tagEntity;
        QMemoTagEntity memoTag = QMemoTagEntity.memoTagEntity;

        // 1. Querydsl을 사용하여 TagEntity와 해당 태그에 연결된 고유한 memoId의 개수를 함께 조회
        List<Tuple> results = queryFactory
                .select(
                        tag, // TagEntity 전체 선택
                        memoTag.memoId.countDistinct() // 해당 태그와 연결된 고유 memoId 개수 계산
                )
                .from(tag)
                .innerJoin(memoTag).on(memoTag.tagId.eq(tag.id))
                .where(memoTag.memoId.in(memoIds))
                .groupBy(tag.id)
                .fetch();

        // 2. 조회 결과(Tuple 리스트)를 List<TagDetail>로 변환하고 사용자 필터링 적용
        return results.stream()
                .map(tuple -> {
                    TagEntity tagEntity = tuple.get(tag);
                    Long memoCount = tuple.get(1, Long.class);

                    return TagDetail.of(mapToDomain(tagEntity), (memoCount != null) ? memoCount : 0L);
                })
                .collect(Collectors.toList()); // 최종 List<TagDetail>로 수집
    }

    @Override
    public Map<Long, List<Tag>> loadAllInMemos(List<Long> memoIds) { // 반환 타입 변경
        if (memoIds == null || memoIds.isEmpty()) {
            return Collections.emptyMap();
        }

        QTagEntity tag = QTagEntity.tagEntity;
        QMemoTagEntity memoTag = QMemoTagEntity.memoTagEntity;

        List<Tuple> results = queryFactory
                .select(memoTag.memoId, tag)
                .from(tag)
                .innerJoin(memoTag).on(memoTag.tagId.eq(tag.id))
                .where(memoTag.memoId.in(memoIds))
                .fetch();
        Map<Long, List<Tag>> resultMap = results.stream()
                .collect(Collectors.groupingBy(
                        tuple -> tuple.get(memoTag.memoId),
                        Collectors.mapping(
                                tuple -> mapToDomain(tuple.get(tag)),
                                Collectors.toList())
                ));

        memoIds.forEach(memoId -> resultMap.putIfAbsent(memoId, Collections.emptyList()));

        return resultMap;
    }

    @Override
    public List<Tag> loadAllByMemoId(Long memoId) {
        return loadAllInMemos(List.of(memoId)).get(memoId);
    }

    @Override
    public void saveAllMemoTagLink(List<Long> tagIds, Long memoId) {
        List<MemoTagEntity> memoTagEntity = tagIds.stream().map(tagId -> MemoTagEntity.of(tagId, memoId)).toList();
        memoTagJpaRepository.saveAll(memoTagEntity);
    }

    @Override
    public void deleteAllMemoTagLink(List<Long> tagIds, Long memoId) {
        memoTagJpaRepository.deleteAllByTagIdIsInAndMemoId(tagIds, memoId);
    }

    private Tag mapToDomain(TagEntity tagEntity) {
        return Tag.withId(
                tagEntity.getId(),
                tagEntity.getOwnerUserNo(),
                tagEntity.getOfficeNo(),
                tagEntity.getTagName()
        );
    }
}
