package com.intern.memo.adapter.infrasturcture.persistence.memo.entity;

import com.intern.memo.domain.memo.Reaction;
import lombok.*;

import javax.persistence.*;
import javax.validation.constraints.NotNull;

@Builder(access = AccessLevel.PRIVATE)
@Entity
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Table(
        name = "reaction",
        uniqueConstraints = @UniqueConstraint(columnNames = {"memoId", "userNo", "emoji"})
)
public class ReactionEntity {
    @Id
    @Column
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column
    @NotNull
    private Long userNo;

    @Column
    @NotNull
    private Long memoId;

    @Column
    @NotNull
    private String emoji;

    public static ReactionEntity from(Reaction reaction) {
        return ReactionEntity.builder()
                .userNo(reaction.getUserNo())
                .memoId(reaction.getMemoId())
                .emoji(reaction.getEmoji())
                .build();
    }
}