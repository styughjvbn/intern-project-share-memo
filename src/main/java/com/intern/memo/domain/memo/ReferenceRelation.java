package com.intern.memo.domain.memo;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.util.List;

@Getter
@ToString
@NoArgsConstructor
@AllArgsConstructor
public class ReferenceRelation {
    private List<Long> referencingMemoIds;
    private List<Long> referencedByMemoIds;
}
