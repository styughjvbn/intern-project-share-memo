package com.intern.memo.adapter.infrasturcture.persistence.memo;

import com.intern.memo.adapter.infrasturcture.persistence.association.entity.QMemoTagEntity;
import com.intern.memo.adapter.infrasturcture.persistence.fileasset.entity.QFileAssetEntity;
import com.intern.memo.adapter.infrasturcture.persistence.memo.entity.*;
import com.intern.memo.adapter.infrasturcture.persistence.mention.entity.QMentionEntity;
import com.intern.memo.application.dto.MemoQueryFilter;
import com.intern.memo.application.port.MemoQueryPort;
import com.intern.memo.common.OfficeUser;
import com.intern.memo.domain.memo.*;
import com.intern.memo.domain.mention.MentionType;
import com.querydsl.core.BooleanBuilder;
import com.querydsl.core.Tuple;
import com.querydsl.core.types.EntityPath;
import com.querydsl.core.types.Order;
import com.querydsl.core.types.OrderSpecifier;
import com.querydsl.core.types.dsl.NumberPath;
import com.querydsl.core.types.dsl.PathBuilder;
import com.querydsl.jpa.impl.JPAQueryFactory;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;

import java.util.*;
import java.util.stream.Collectors;

@Repository
@RequiredArgsConstructor
public class MemoQueryAdapter implements MemoQueryPort {

    private final MemoJpaRepository memoJpaRepository;
    private final ReactionJpaRepository reactionJpaRepository;
    private final MemoReferenceJpaRepository memoReferenceJpaRepository;
    private final JPAQueryFactory queryFactory;

    @Override
    public Memo load(Long memoId) {
        MemoEntity memoEntity = memoJpaRepository.findById(memoId).orElseThrow();
        return Memo.withId(
                memoId,
                memoEntity.getOwnerUserNo(),
                memoEntity.getOfficeNo(),
                memoEntity.getCreatedAt(),
                memoEntity.getUpdatedAt(),
                new MarkdownFeatures(
                        memoEntity.getRawText(),
                        memoEntity.getIsTaskAllCompleted(),
                        memoEntity.getHasTaskList(),
                        memoEntity.getHasCodeBlock(),
                        memoEntity.getHasLink()
                ),
                memoEntity.getShareRangeType(),
                ReplyInfo.createRootMemo(),
                memoEntity.getIsDeleted(),
                memoEntity.getIsArchived(),
                loadAllReferencingMemoIdsInMemos(List.of(memoId)).get(memoId),
                loadAllAttachedFileAssetIdsInMemos(List.of(memoId)).get(memoId),
                loadAllMentionIdsInMemos(List.of(memoId)).get(memoId),
                loadAllTagIdsInMemos(List.of(memoId)).get(memoId)
        );
    }

    private <T> Map<Long, List<Long>> loadMemoRelatedIds(
            List<Long> memoIds,
            EntityPath<T> entityPath,
            NumberPath<Long> memoIdPath,
            NumberPath<Long> relatedIdPath
    ) {
        if (memoIds == null || memoIds.isEmpty()) {
            return Collections.emptyMap();
        }

        List<Tuple> queryResult = queryFactory
                .select(memoIdPath, relatedIdPath)
                .from(entityPath)
                .where(memoIdPath.in(memoIds))
                .fetch();

        Map<Long, List<Long>> result = memoIds.stream()
                .collect(Collectors.toMap(memoId -> memoId, memoId -> new ArrayList<>()));

        queryResult.forEach(tuple -> {
            Long memoId = tuple.get(memoIdPath);
            Long relatedId = tuple.get(relatedIdPath);
            if (memoId != null) {
                result.get(memoId).add(relatedId);
            }
        });

        return result;
    }

    private Map<Long, List<Long>> loadAllReferencingMemoIdsInMemos(List<Long> memoIds) {
        QMemoReferenceEntity qMemoReferenceEntity = QMemoReferenceEntity.memoReferenceEntity;
        return loadMemoRelatedIds(
                memoIds,
                qMemoReferenceEntity,
                qMemoReferenceEntity.memoId,
                qMemoReferenceEntity.referencedMemoId
        );
    }

    private Map<Long, List<Long>> loadAllAttachedFileAssetIdsInMemos(List<Long> memoIds) {
        QFileAssetEntity qFileAssetEntity = QFileAssetEntity.fileAssetEntity;
        return loadMemoRelatedIds(
                memoIds,
                qFileAssetEntity,
                qFileAssetEntity.memoId,
                qFileAssetEntity.id
        );
    }

    private Map<Long, List<Long>> loadAllMentionIdsInMemos(List<Long> memoIds) {
        QMentionEntity qMentionEntity = QMentionEntity.mentionEntity;
        return loadMemoRelatedIds(
                memoIds,
                qMentionEntity,
                qMentionEntity.memoId,
                qMentionEntity.id
        );
    }

    private Map<Long, List<Long>> loadAllTagIdsInMemos(List<Long> memoIds) {
        QMemoTagEntity qMemoTagEntity = QMemoTagEntity.memoTagEntity;
        return loadMemoRelatedIds(
                memoIds,
                qMemoTagEntity,
                qMemoTagEntity.memoId,
                qMemoTagEntity.tagId
        );
    }

    @Override
    public List<Long> loadAllReferenceBacklink(Long memoId) {
        return loadAllReferenceBacklinksInMemos(List.of(memoId)).get(memoId);
    }

    @Override
    public Map<Long, List<Long>> loadAllReferenceBacklinksInMemos(List<Long> memoIds) {
        if (memoIds == null || memoIds.isEmpty()) {
            return Collections.emptyMap();
        }

        List<MemoReferenceEntity> incomingRefs = memoReferenceJpaRepository.findByReferencedMemoIdIn(memoIds);

        Map<Long, List<Long>> backlink = incomingRefs.stream()
                .collect(Collectors.groupingBy(
                        MemoReferenceEntity::getReferencedMemoId, // 참조 당하는 ID 기준 그룹화
                        Collectors.mapping(MemoReferenceEntity::getMemoId, Collectors.toList()) // 참조하는 ID 수집
                ));

        memoIds.forEach(memoId -> backlink.putIfAbsent(memoId, Collections.emptyList()));

        return backlink;
    }

    @Override
    public List<Reaction> loadAllReaction(Long memoId) {
        return loadAllReactionInMemos(List.of(memoId)).get(memoId);
    }

    @Override
    public Map<Long, List<Reaction>> loadAllReactionInMemos(List<Long> memoIds) {
        if (memoIds == null || memoIds.isEmpty()) {
            return Collections.emptyMap();
        }
        List<ReactionEntity> allReactionEntities = reactionJpaRepository.findAllByMemoIdIn(memoIds);

        return allReactionEntities.stream()
                .collect(Collectors.groupingBy(
                        ReactionEntity::getMemoId,
                        Collectors.mapping(reactionEntity -> Reaction.from(
                                reactionEntity.getMemoId(),
                                reactionEntity.getUserNo(),
                                reactionEntity.getEmoji()
                        ), Collectors.toList())
                ));
    }

    @Override
    public String loadRawText(Long memoId) {
        QMemoEntity memo = QMemoEntity.memoEntity;

        return queryFactory
                .select(memo.rawText)
                .from(memo)
                .where(memo.id.eq(memoId))
                .fetchOne();
    }

    @Override
    public String loadHtmlText(Long memoId) {
        return loadAllHtmlTextInMemos(List.of(memoId)).get(memoId);
    }

    @Override
    public Map<Long, String> loadAllHtmlTextInMemos(List<Long> memoIds) {
        QMemoEntity memo = QMemoEntity.memoEntity;

        List<Tuple> memoHtmlText = queryFactory
                .select(memo.id, memo.htmlText)
                .from(memo)
                .where(memo.id.in(memoIds))
                .fetch();
        return memoHtmlText.stream()
                .collect(Collectors.toMap(
                        tuple -> tuple.get(memo.id),
                        tuple -> {
                            String html = tuple.get(memo.htmlText);
                            return (html != null) ? html : "";
                        },
                        (existingValue, newValue) -> existingValue
                ));
    }


    @Override
    public List<Memo> loadAllAccessibleMemo(OfficeUser officeUser, MemoQueryFilter memoQueryFilter, Pageable pageable) {
        QMemoEntity memo = QMemoEntity.memoEntity;
        QMentionEntity mention = QMentionEntity.mentionEntity;

        // 기본 접근 조건
        BooleanBuilder whereClause = baseAccessCondition(officeUser, memo, mention);
        // 필터 조건 추가
        whereClause.and(applyMemoQueryFilter(memoQueryFilter, memo, mention));

        List<MemoEntity> memoEntities = queryFactory
                .selectDistinct(memo)
                .from(memo)
                .leftJoin(mention).on(mention.memoId.eq(memo.id))
                .where(whereClause)
                .orderBy(getOrderSpecifiers(pageable.getSort(), memo))
                .offset(pageable.getOffset())
                .limit(pageable.getPageSize())
                .fetch();
        List<Long> memoIds = memoEntities.stream().map(MemoEntity::getId).toList();

        Map<Long, List<Long>> attachedFileAssetIds = loadAllAttachedFileAssetIdsInMemos(memoIds);
        Map<Long, List<Long>> mentionIds = loadAllMentionIdsInMemos(memoIds);
        Map<Long, List<Long>> tagIds = loadAllTagIdsInMemos(memoIds);
        Map<Long, List<Long>> referencingMemoIds = loadAllReferencingMemoIdsInMemos(memoIds);

        return memoEntities.stream().map(memoEntity ->
                Memo.withId(
                        memoEntity.getId(),
                        memoEntity.getOwnerUserNo(),
                        memoEntity.getOfficeNo(),
                        memoEntity.getCreatedAt(),
                        memoEntity.getUpdatedAt(),
                        new MarkdownFeatures(
                                memoEntity.getRawText(),
                                memoEntity.getIsTaskAllCompleted(),
                                memoEntity.getHasTaskList(),
                                memoEntity.getHasCodeBlock(),
                                memoEntity.getHasLink()
                        ),
                        memoEntity.getShareRangeType(),
                        ReplyInfo.createRootMemo(),
                        memoEntity.getIsDeleted(),
                        memoEntity.getIsArchived(),
                        referencingMemoIds.get(memoEntity.getId()),
                        attachedFileAssetIds.get(memoEntity.getId()),
                        mentionIds.get(memoEntity.getId()),
                        tagIds.get(memoEntity.getId())
                )).toList();
    }

    @Override
    public List<Long> loadAllAccessibleMemoId(OfficeUser officeUser) {
        QMemoEntity memo = QMemoEntity.memoEntity;
        QMentionEntity mention = QMentionEntity.mentionEntity;

        return queryFactory
                .selectDistinct(memo.id)
                .from(memo)
                .leftJoin(mention).on(mention.memoId.eq(memo.id))
                .where(baseAccessCondition(officeUser, memo, mention))
                .fetch();
    }

    @Override
    public List<Long> loadAllAccessibleMemoIdInMemos(OfficeUser officeUser, List<Long> memoIds) {
        QMemoEntity memo = QMemoEntity.memoEntity;
        QMentionEntity mention = QMentionEntity.mentionEntity;

        return queryFactory
                .selectDistinct(memo.id)
                .from(memo)
                .leftJoin(mention).on(mention.memoId.eq(memo.id))
                .where(
                        memo.id.in(memoIds)
                                .and(baseAccessCondition(officeUser, memo, mention))
                )
                .fetch();
    }

    @Override
    public List<Long> loadAllAccessibleMemoIdWithoutMine(OfficeUser officeUser) {
        QMemoEntity memo = QMemoEntity.memoEntity;
        QMentionEntity mention = QMentionEntity.mentionEntity;

        return queryFactory
                .selectDistinct(memo.id)
                .from(memo)
                .leftJoin(mention).on(mention.memoId.eq(memo.id))
                .where(
                        memo.ownerUserNo.ne(officeUser.userNo())
                                .and(baseAccessCondition(officeUser, memo, mention))
                )
                .fetch();

    }

    private BooleanBuilder applyMemoQueryFilter(MemoQueryFilter filter, QMemoEntity memo, QMentionEntity mention) {
        BooleanBuilder builder = new BooleanBuilder();

        if (filter == null) {
            return builder; // 필터가 없으면 빈 조건 반환
        }
        // 키워드 검색 (rawText 내용 검색)
        if (StringUtils.hasText(filter.keyword())) {
            builder.and(memo.rawText.containsIgnoreCase(filter.keyword()));
        }

        //in 조건
        Set<Long> memoIds = new HashSet<>();
        boolean hasInCondition = false;
        if (filter.tagIds() != null && !filter.tagIds().isEmpty()) {
            hasInCondition = true;
            QMemoTagEntity memoTag = QMemoTagEntity.memoTagEntity;

            List<Long> memoId = queryFactory
                    .selectDistinct(memoTag.memoId)
                    .from(memoTag)
                    .where(memoTag.tagId.in(filter.tagIds()))
                    .fetch();
            memoIds.addAll(memoId);
        }
        if (filter.mentionedTargetUserNos() != null && !filter.mentionedTargetUserNos().isEmpty()) {
            hasInCondition = true;
            List<Long> memoId = queryFactory
                    .selectDistinct(mention.memoId)
                    .from(mention)
                    .where(mention.mentionType.eq(MentionType.USER)
                            .and(mention.targetId.in(filter.mentionedTargetUserNos())))
                    .fetch();
            memoIds.addAll(memoId);
        }
        if (hasInCondition) {
            builder.and(memo.id.in(memoIds));
        }


        // Boolean 필드 조건
        if (filter.isTaskAllCompleted() != null) {
            builder.and(memo.isTaskAllCompleted.eq(filter.isTaskAllCompleted()));
        }
        if (filter.hasTaskList() != null) {
            builder.and(memo.hasTaskList.eq(filter.hasTaskList()));
        }
        if (filter.hasCodeBlock() != null) {
            builder.and(memo.hasCodeBlock.eq(filter.hasCodeBlock()));
        }
        if (filter.hasLink() != null) {
            builder.and(memo.hasLink.eq(filter.hasLink()));
        }

        // 생성일자 범위 조건
        if (filter.startCreateDate() != null) {
            builder.and(memo.createdAt.goe(filter.startCreateDate())); // goe: greater or equal
        }
        if (filter.endCreateDate() != null) {
            builder.and(memo.createdAt.loe(filter.endCreateDate())); // loe: less or equal
        }

        return builder;
    }

    private OrderSpecifier<?>[] getOrderSpecifiers(Sort sort, QMemoEntity qEntity) {
        List<OrderSpecifier<?>> orderSpecifiers = new ArrayList<>();

        if (sort != null && !sort.isEmpty()) {
            // MemoEntity의 경로를 기준으로 PathBuilder 생성
            PathBuilder<MemoEntity> entityPath = new PathBuilder<>(MemoEntity.class, qEntity.getMetadata().getName());
            for (Sort.Order order : sort) {
                Order direction = order.isAscending() ? Order.ASC : Order.DESC;
                String propertyName = order.getProperty();
                try {
                    // 정렬 속성 경로 생성
                    PathBuilder<Object> propertyPath = entityPath.get(propertyName, Object.class);
                    orderSpecifiers.add(new OrderSpecifier(direction, propertyPath));
                } catch (Exception e) {
                    // MemoEntity에 해당 속성이 없으면 정렬 조건에서 제외 (또는 로깅)
                    // log.warn("Could not apply sort for property: {}", propertyName, e);
                }
            }
        }

        // 정렬 조건이 없거나 유효한 속성이 없으면 기본 정렬 적용 (예: 최신 수정순)
        if (orderSpecifiers.isEmpty()) {
            orderSpecifiers.add(new OrderSpecifier<>(Order.DESC, qEntity.updatedAt));
        }

        return orderSpecifiers.toArray(new OrderSpecifier[0]);
    }

    private BooleanBuilder baseAccessCondition(OfficeUser officeUser, QMemoEntity memo, QMentionEntity mention) {
        BooleanBuilder officeScope = new BooleanBuilder()
                .and(memo.officeNo.eq(officeUser.officeNo()));

        BooleanBuilder accessScope = new BooleanBuilder()
                .or(memo.ownerUserNo.eq(officeUser.userNo()))
                .or(memo.shareRangeType.eq(ShareRangeType.EVERYONE))
                .or(
                        mention.mentionType.eq(MentionType.USER)
                                .and(memo.shareRangeType.eq(ShareRangeType.MENTIONED))
                                .and(mention.targetId.eq(officeUser.userNo()))
                );

        return officeScope.and(accessScope);
    }
}
