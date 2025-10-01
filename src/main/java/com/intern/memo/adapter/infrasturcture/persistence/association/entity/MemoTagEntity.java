package com.intern.memo.adapter.infrasturcture.persistence.association.entity;

import lombok.*;

import javax.persistence.*;
import javax.validation.constraints.NotNull;

@Builder(access = AccessLevel.PRIVATE)
@Entity
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Table(
        name = "memo_tag"
)
public class MemoTagEntity {
    @Id
    @Column
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column
    @NotNull
    private Long memoId;
    
    @Column
    @NotNull
    private Long tagId;
    
    public static MemoTagEntity of(Long tagId, Long memoId) {
        return MemoTagEntity.builder()
                .tagId(tagId)
                .memoId(memoId).build();
    }
}