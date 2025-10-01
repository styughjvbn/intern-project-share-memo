package com.intern.memo.adapter.infrasturcture.persistence.mention.entity;


import com.intern.memo.domain.mention.Mention;
import com.intern.memo.domain.mention.MentionType;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;

import javax.persistence.*;
import javax.validation.constraints.NotNull;
import java.time.LocalDateTime;

@Entity
@Getter
@Builder(access = AccessLevel.PRIVATE)
@NoArgsConstructor
@AllArgsConstructor
@Table(
        name = "mention",
        uniqueConstraints = @UniqueConstraint(columnNames = {"mentionType", "targetId", "memoId"})
)
public class MentionEntity {
    @Id
    @Column
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column
    @NotNull
    private Long targetId;

    @Column
    @NotNull
    private Long memoId;

    @Column
    @NotNull
    private MentionType mentionType;

    @Column
    @NotNull
    private Long mentionedBy;
    
    @Column
    @NotNull
    @CreatedDate
    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();
    
    public static MentionEntity from(Mention mention) {
        return MentionEntity.builder()
                .id(mention.getId())
                .targetId(mention.getTargetId())
                .memoId(mention.getMemoId())
                .mentionType(mention.getMentionType())
                .mentionedBy(mention.getMentionedBy()).build();
    }
}