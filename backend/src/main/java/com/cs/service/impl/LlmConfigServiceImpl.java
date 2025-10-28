package com.cs.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.cs.entity.LlmConfig;
import com.cs.service.LlmConfigService;
import com.cs.mapper.LlmConfigMapper;
import org.springframework.stereotype.Service;

/**
* @author cs
* @description 针对表【llm_config(大模型配置表)】的数据库操作Service实现
* @createDate 2025-10-26 14:54:36
*/
@Service
public class LlmConfigServiceImpl extends ServiceImpl<LlmConfigMapper, LlmConfig>
    implements LlmConfigService{

}




