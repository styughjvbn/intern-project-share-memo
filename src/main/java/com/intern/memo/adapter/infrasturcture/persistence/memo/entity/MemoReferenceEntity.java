package com.intern.memo.adapter.infrasturcture.persistence.memo.entity;

import lombok.*;

import javax.persistence.*;
import javax.validation.constraints.NotNull;

@Builder(access = AccessLevel.PRIVATE)
@Entity
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "memo_reference")
public class MemoReferenceEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column
    @NotNull
    private Long memoId;

    @Column
    @NotNull
    private Long referencedMemoId;

    public static MemoReferenceEntity of(Long memoId, Long referencedMemoId){
        return MemoReferenceEntity.builder()
                .memoId(memoId)
                .referencedMemoId(referencedMemoId).build();
    }
}
