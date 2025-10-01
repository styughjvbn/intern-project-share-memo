도메인 엔티티들과 외부 세계와의 연결을 통해 기능 로직을 담당하는 계층입니다.
```
application
├── port // 도메인이 외부 세계에 의존하지 않도록 의존성을 역전시키는 인터페이스
│   └── MemoRepositoryPort
└── service // port와 도메인 엔티티들을 활용하여 기능 로직을 구현
    └── MemoService
```