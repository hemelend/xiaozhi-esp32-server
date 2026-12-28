package xiaozhi.common.utils;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

import lombok.Data;

/**
 * Tree Node,All that needs to be done for tree nodes.,We all need to inherit the class.
 * Copyright (c) Everyone open. All rights reserved.
 * Website: https://www.renren.io
 */
@Data
public class TreeNode<T> implements Serializable {

    /**
     * Primary Key
     */
    private Long id;
    /**
     * SuperiorID
     */
    private Long pid;
    /**
     * Subpoint List
     */
    private List<T> children = new ArrayList<>();

}