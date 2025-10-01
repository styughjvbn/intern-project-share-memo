외부 세계와의 연결을 담당하는 세부적인 구현체들이 위치합니다.

```
adapter
├── infrasturcture 
│   ├── client // 외부 api 연결
│   │   ├── request
│   │   │   └── AccountRequest
│   │   └── response
│   │   │   └── AccountResponse
│   │   └── AccountClient
│   └── persistence // 데이터 지속성을 위한 시스템 연결
│       ├── entity
│       │   └── MemoEntity
│       └── MemoJpaRepository 
├── library // 외부 library 활용
│   └── CommonMarkdownParser
└── web // 외부에서 들어오는 api 요청 연결
    ├── request
    │   └── MemoRequest
    └── response
    │   └── MemoResponse
    └── MemoController
```