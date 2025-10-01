package com.intern.memo.domain.user;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.ToString;
@Getter
@ToString
@NoArgsConstructor
@AllArgsConstructor
public class User {
    private Long id;
    private Long userNo;
    private Long officeNo;
    private Role role;
    private String name;
    private PersonalSetting personalSetting;
}