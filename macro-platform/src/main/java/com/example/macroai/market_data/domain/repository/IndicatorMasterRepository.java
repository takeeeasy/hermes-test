package com.example.macroai.market_data.domain.repository;

import com.example.macroai.market_data.domain.model.IndicatorMaster;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface IndicatorMasterRepository extends JpaRepository<IndicatorMaster, Long> {

    Optional<IndicatorMaster> findByCode(String code);

    boolean existsByCode(String code);

    List<IndicatorMaster> findByActiveTrueOrderByGroupCodeAscDisplayOrderAscCodeAsc();

    @Query("""
        select m from IndicatorMaster m
        where m.active = true
          and (:group is null or m.groupCode = :group)
          and (:keyword is null or lower(m.code) like concat('%', lower(:keyword), '%')
               or lower(m.name) like concat('%', lower(:keyword), '%'))
        """)
    Page<IndicatorMaster> search(@Param("group") String group, @Param("keyword") String keyword, Pageable pageable);
}
