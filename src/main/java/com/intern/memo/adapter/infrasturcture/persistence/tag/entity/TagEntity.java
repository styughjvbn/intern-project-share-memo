package com.intern.memo.adapter.infrasturcture.persistence.tag.entity;

import com.intern.memo.domain.tag.Tag;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import javax.persistence.*;
import javax.validation.constraints.NotNull;
import java.time.LocalDateTime;

@Builder(access = AccessLevel.PRIVATE)
@Entity
@Getter
@NoArgsConstructor
@AllArgsConstructor
@EntityListeners(AuditingEntityListener.class)
@Table(
        name = "tag",
        uniqueConstraints = @UniqueConstraint(columnNames = {"ownerUserNo", "tagName"})
)
public class TagEntity {
    @Id
    @Column
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column
    @NotNull
    private Long ownerUserNo;

    @Column
    @NotNull
    private Long officeNo;

    @Column
    @NotNull
    private String tagName;

    @Column
    @NotNull
    @CreatedDate
    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column
    @NotNull
    @LastModifiedDate
    @Builder.Default
    private LocalDateTime updatedAt = LocalDateTime.now();

    public static TagEntity from(Tag tag) {
        return TagEntity.builder()
                .id(tag.getId())
                .ownerUserNo(tag.getOwnerUserNo())
                .officeNo(tag.getOfficeNo())
                .tagName(tag.getTagName()).build();
    }
}
