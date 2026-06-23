package com.example.attendance.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.attendance.dto.BusinessTripDTO;
import com.example.attendance.entity.BusinessTrip;

public interface BusinessTripService {
    BusinessTrip submit(BusinessTripDTO dto, Long userId);
    void withdraw(Long id, Long userId);
    BusinessTrip getById(Long id);
    Page<BusinessTrip> listByUser(Long userId, int page, int size, String status);
    Page<BusinessTrip> listPending(Long managerId, int page, int size);
    Page<BusinessTrip> listAllPending(int page, int size);
}
