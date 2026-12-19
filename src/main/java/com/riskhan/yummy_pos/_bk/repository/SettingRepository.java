package com.riskhan.yummy_pos._bk.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.riskhan.yummy_pos._bk.entity.Setting;
import com.riskhan.yummy_pos._bk.enums.SettingKey;

public interface SettingRepository extends JpaRepository<Setting, SettingKey> {
}
