package xiaozhi.common.service;

import java.io.Serializable;
import java.util.Collection;

import com.baomidou.mybatisplus.core.conditions.Wrapper;

/**
 * Base service interface; all service interfaces should extend this interface.
 * Copyright (c) Everyone open. All rights reserved.
 * Website: https://www.renren.io
 */
public interface BaseService<T> {
    Class<T> currentModelClass();

    /**
     * <p>
     * Insert one record, selecting fields according to the insert strategy.
     * </p>
     *
     * @param entity Entity object.
     */
    boolean insert(T entity);

    /**
     * <p>
     * Insert records in a batch. This method does not support Oracle or SQL Server.
     * </p>
     *
     * @param entityList Collection of entity objects.
     */
    boolean insertBatch(Collection<T> entityList);

    /**
     * <p>
     * Insert records in a batch. This method does not support Oracle or SQL Server.
     * </p>
     *
     * @param entityList Collection of entity objects.
     * @param batchSize  Number of records per batch.
     */
    boolean insertBatch(Collection<T> entityList, int batchSize);

    /**
     * <p>
     * Update selected fields by ID.
     * </p>
     *
     * @param entity Entity object.
     */
    boolean updateById(T entity);

    /**
     * <p>
     * Update records matching the whereEntity conditions.
     * </p>
     *
     * @param entity        Entity object.
     * @param updateWrapper Wrapper for entity update operations.
     *                      {@link com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper}
     */
    boolean update(T entity, Wrapper<T> updateWrapper);

    /**
     * <p>
     * Update records by ID in a batch.
     * </p>
     *
     * @param entityList Collection of entity objects.
     */
    boolean updateBatchById(Collection<T> entityList);

    /**
     * <p>
     * Update records by ID in a batch.
     * </p>
     *
     * @param entityList Collection of entity objects.
     * @param batchSize  Number of records per batch.
     */
    boolean updateBatchById(Collection<T> entityList, int batchSize);

    /**
     * <p>
     * Find a record by ID.
     * </p>
     *
     * @param id Primary key ID.
     */
    T selectById(Serializable id);

    /**
     * <p>
     * Delete a record by ID.
     * </p>
     *
     * @param id Primary key ID.
     */
    boolean deleteById(Serializable id);

    /**
     * <p>
     * Delete records by ID in a batch.
     * </p>
     *
     * @param idList List of primary key IDs.
     */
    boolean deleteBatchIds(Collection<? extends Serializable> idList);
}
