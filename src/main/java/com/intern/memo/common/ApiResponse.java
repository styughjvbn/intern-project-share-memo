package com.intern.memo.common;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public class ApiResponse {
    private Meta meta;
    private Object data;

    public ApiResponse() {}

    public static ApiResponse ofObject(Object data) {
        ApiResponse r = new ApiResponse();
        r.setData(data);
        return r;
    }

    public static ApiResponse ofPage(Object data, int limit, long offset, long total) {
        ApiResponse r = new ApiResponse();
        r.setData(data);
        Meta m = new Meta();
        PageResponse p = new PageResponse();
        p.setLimit(limit);
        p.setOffset(offset);
        p.setTotal(total);
        m.setPage(p);
        r.setMeta(m);
        return r;
    }

    // getters/setters
    public Meta getMeta() { return meta; }
    public void setMeta(Meta meta) { this.meta = meta; }
    public Object getData() { return data; }
    public void setData(Object data) { this.data = data; }

    // ----- nested types (스키마 대응) -----
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class Meta {
        private PageResponse page;
        public PageResponse getPage() { return page; }
        public void setPage(PageResponse page) { this.page = page; }
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class PageResponse {
        private Integer limit;
        private Long offset;
        private Long total;

        public Integer getLimit() { return limit; }
        public void setLimit(Integer limit) { this.limit = limit; }
        public Long getOffset() { return offset; }
        public void setOffset(Long offset) { this.offset = offset; }
        public Long getTotal() { return total; }
        public void setTotal(Long total) { this.total = total; }
    }
}