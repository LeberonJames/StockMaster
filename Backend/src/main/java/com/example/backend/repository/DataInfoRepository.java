package com.example.backend.repository;

import com.example.backend.entity.DataInfo;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DataInfoRepository extends JpaRepository<DataInfo, Integer> {

    List<DataInfo> findByUserIdOrDataTypeOrderByDataIdDesc(String userId, Integer dataType);

    Page<DataInfo> findAllByOrderByDataIdDesc(Pageable pageable);
}
