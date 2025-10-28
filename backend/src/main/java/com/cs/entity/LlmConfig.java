package com.cs.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 大模型配置表
 * @TableName llm_config
 */
@TableName(value ="llm_config")
@Data
@AllArgsConstructor
@NoArgsConstructor
public class LlmConfig implements Serializable {
    /**
     * 主键
     */
    @TableId(type = IdType.AUTO)
    private Integer id;

    /**
     * 模型名称
     */
    private String name;

    /**
     * 接口地址
     */
    private String baseUrl;

    /**
     * 接口密钥
     */
    private String apiKey;

    /**
     * 模型标识，如 gpt-4o、glm-4 等
     */
    private String model;

    /**
     * 是否启用 1启用 0禁用
     */
    private Boolean enable;

    /**
     * 备注说明
     */
    private String remark;

    @TableField(exist = false)
    private static final long serialVersionUID = 1L;

}
