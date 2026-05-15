-- 切换到我们已经创建好的健身项目数据库
USE fitness_app;

-- 1. 用户表：存储所有注册用户的账号信息
CREATE TABLE `user` (
  `user_id` int NOT NULL AUTO_INCREMENT COMMENT '用户ID，主键',
  `username` varchar(50) NOT NULL COMMENT '登录账号',
  `password` varchar(32) NOT NULL COMMENT 'MD5加密后的密码',
  `email` varchar(50) NOT NULL COMMENT '用户邮箱',
  `current_token` varchar(512) DEFAULT NULL COMMENT '当前有效登录token',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '注册时间',
  PRIMARY KEY (`user_id`),
  UNIQUE KEY `uk_username` (`username`),
  UNIQUE KEY `email` (`email`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

-- 2. 运动记录表：存储用户添加的每一条运动记录
CREATE TABLE `sport_record` (
  `record_id` int NOT NULL AUTO_INCREMENT COMMENT '记录ID，主键',
  `user_id` int NOT NULL COMMENT '所属用户ID，关联user表',
  `sport_type` varchar(20) NOT NULL COMMENT '运动类型',
  `duration` int NOT NULL COMMENT '运动时长，单位：分钟',
  `calorie` int NOT NULL COMMENT '消耗卡路里，单位：大卡',
  `sport_date` date NOT NULL COMMENT '运动日期',
  `remark` varchar(200) DEFAULT '' COMMENT '备注',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`record_id`),
  KEY `idx_user_id` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='运动记录表';

-- 3. 步数记录表：存储用户每天的步数数据
CREATE TABLE `step_record` (
  `step_id` int NOT NULL AUTO_INCREMENT COMMENT '步数ID，主键',
  `user_id` int NOT NULL COMMENT '所属用户ID',
  `step_count` int NOT NULL DEFAULT '0' COMMENT '当日步数',
  `calorie` int NOT NULL DEFAULT '0' COMMENT '当日消耗',
  `record_date` date NOT NULL COMMENT '记录日期',
  PRIMARY KEY (`step_id`),
  UNIQUE KEY `uk_user_date` (`user_id`,`record_date`),
  KEY `idx_user_id` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='步数记录表';

-- 4. 运动计划表：存储用户创建的运动提醒计划
CREATE TABLE `sport_plan` (
  `plan_id` int NOT NULL AUTO_INCREMENT COMMENT '计划ID，主键',
  `user_id` int NOT NULL COMMENT '所属用户ID',
  `plan_name` varchar(50) NOT NULL COMMENT '计划名称',
  `sport_content` varchar(200) NOT NULL COMMENT '运动内容',
  `remind_time` time NOT NULL COMMENT '提醒时间',
  `repeat_cycle` varchar(20) DEFAULT '每天' COMMENT '重复周期',
  `is_finish` tinyint NOT NULL DEFAULT '0' COMMENT '是否完成：0-未完成 1-已完成',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`plan_id`),
  KEY `idx_user_id` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='运动计划表';

-- 5. 健身动作表：存储健身动作的图文指导内容
CREATE TABLE `sport_action` (
  `action_id` int NOT NULL AUTO_INCREMENT COMMENT '动作ID',
  `action_name` varchar(50) NOT NULL COMMENT '动作名称',
  `action_desc` text NOT NULL COMMENT '动作描述',
  `action_img` varchar(255) DEFAULT '' COMMENT '动作图片地址',
  PRIMARY KEY (`action_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='健身动作表';