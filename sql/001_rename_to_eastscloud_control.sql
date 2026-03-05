-- EastsCloud Control Backend migration
-- Safe-ish migration from legacy opt_code/code_info naming

CREATE DATABASE IF NOT EXISTS `eastscloud_control` CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

-- If legacy DB exists, run inside it first and then migrate data.
-- USE `opt_code`;

-- Ensure target table exists in new DB
CREATE TABLE IF NOT EXISTS `eastscloud_control`.`control_code_info` (
  `id` BIGINT NOT NULL AUTO_INCREMENT,
  `account` VARCHAR(255) NULL,
  `accountId` VARCHAR(255) NULL,
  `algorithm` VARCHAR(64) NULL,
  `appname` VARCHAR(255) NULL,
  `digits` INT NULL,
  `code_interval` INT NULL,
  `issuer` VARCHAR(255) NULL,
  `secret` VARCHAR(255) NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- Optional one-time copy from old table (run only if old data exists)
-- INSERT INTO `eastscloud_control`.`control_code_info`
-- (`account`,`accountId`,`algorithm`,`appname`,`digits`,`code_interval`,`issuer`,`secret`)
-- SELECT `account`,`accountId`,`algorithm`,`appname`,`digits`,`code_interval`,`issuer`,`secret`
-- FROM `opt_code`.`code_info`;
