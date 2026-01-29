package com.diup.chat.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.diup.chat.pojo.entity.GeneralStepInfo;

import java.util.List;
import java.util.Map;

public interface GeneralStepInfoMapper extends BaseMapper<GeneralStepInfo> {

	List<Map<String,String>> getGeneralStepInfos();

}
