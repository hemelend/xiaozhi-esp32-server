package xiaozhi.common.page;

import java.io.Serializable;
import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * Page Break Toolbar
 * Copyright (c) Everyone open. All rights reserved.
 * Website: https://www.renren.io
 */
@Data
@Schema(description = "PageData")
public class PageData<T> implements Serializable {
    @Schema(description = "TotalRecordcount")
    private int total;

    @Schema(description = "listData")
    private List<T> list;

    /**
     * Page Break
     *
     * @param list  List Data
     * @param total Total records
     */
    public PageData(List<T> list, long total) {
        this.list = list;
        this.total = (int) total;
    }
}
