-- MySQL dump 10.13  Distrib 5.7.36, for Win64 (x86_64)
--
-- Host: localhost    Database: forum_demo
-- ------------------------------------------------------
-- Server version	5.7.36-log

/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!40101 SET NAMES utf8 */;
/*!40103 SET @OLD_TIME_ZONE=@@TIME_ZONE */;
/*!40103 SET TIME_ZONE='+00:00' */;
/*!40014 SET @OLD_UNIQUE_CHECKS=@@UNIQUE_CHECKS, UNIQUE_CHECKS=0 */;
/*!40014 SET @OLD_FOREIGN_KEY_CHECKS=@@FOREIGN_KEY_CHECKS, FOREIGN_KEY_CHECKS=0 */;
/*!40101 SET @OLD_SQL_MODE=@@SQL_MODE, SQL_MODE='NO_AUTO_VALUE_ON_ZERO' */;
/*!40111 SET @OLD_SQL_NOTES=@@SQL_NOTES, SQL_NOTES=0 */;

--
-- Current Database: `forum_demo`
--

/*!40000 DROP DATABASE IF EXISTS `forum_demo`*/;

CREATE DATABASE /*!32312 IF NOT EXISTS*/ `forum_demo` /*!40100 DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci */;

USE `forum_demo`;

--
-- Table structure for table `admin_account`
--

DROP TABLE IF EXISTS `admin_account`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `admin_account` (
  `id` bigint(20) unsigned NOT NULL AUTO_INCREMENT,
  `username` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL,
  `password_hash` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT 'pbkdf2_sha256$迭代次数$盐$哈希值',
  `created_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_admin_username` (`username`)
) ENGINE=InnoDB AUTO_INCREMENT=2 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='管理员账户';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `admin_account`
--

LOCK TABLES `admin_account` WRITE;
/*!40000 ALTER TABLE `admin_account` DISABLE KEYS */;
INSERT INTO `admin_account` VALUES (1,'admin','pbkdf2_sha256$120000$jsWvoakfVsGjBsmInzdl0w==$5oYmt/RdtU61V5fET/dF4zSax6d37QfgNKvq9Ps+/eg=','2026-12-15 16:27:50.507');
/*!40000 ALTER TABLE `admin_account` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `admin_session`
--

DROP TABLE IF EXISTS `admin_session`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `admin_session` (
  `token` char(64) COLLATE utf8mb4_unicode_ci NOT NULL,
  `admin_id` bigint(20) unsigned NOT NULL,
  `created_at` datetime(3) NOT NULL,
  `expires_at` datetime(3) NOT NULL,
  PRIMARY KEY (`token`),
  KEY `idx_admin_session_admin` (`admin_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='管理员登录会话';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `admin_session`
--

LOCK TABLES `admin_session` WRITE;
/*!40000 ALTER TABLE `admin_session` DISABLE KEYS */;
INSERT INTO `admin_session` VALUES ('034b3c4e2815472e7cd71c30b984d8ac5417e43e6a6f00c125d46cb7934f6bd6',1,'2026-12-15 16:48:39.484','2026-12-16 16:48:39.484'),('041f0d9dd726d5f41a6af62b97b2a3994692197a7ce451b7e9382f8a1d36a27b',1,'2026-12-15 17:04:34.131','2026-12-16 17:04:34.131'),('05ed8c0d01e4c357ef2ccd5b33cadc3b2727f186edf2d00af54112e71db792b9',1,'2026-12-16 19:41:15.102','2026-12-17 19:41:15.102'),('05f38734c5b5ab40678700e9f3745c73d9d760be71b8c25fab794598e8c06844',1,'2026-12-16 20:08:30.042','2026-12-17 20:08:30.042'),('08882026079a2fceb8fc0c1abe3ef72a4de626b188c457a207c3de308163bf80',1,'2026-12-16 19:42:20.323','2026-12-17 19:42:20.323'),('0c5ae842d57c9fb42c85974192777d9f12e41bc758ffb34f12b3be28974822b5',1,'2026-12-15 16:49:04.118','2026-12-16 16:49:04.118'),('0eb6aa848c962d83ab9a12510ed8151ce467689310e4f7d10de242bf56840305',1,'2026-12-16 20:12:00.899','2026-12-17 20:12:00.899'),('0fd889454150690d36f72505209f9058976265096af779e9b8c3af10c1d672b7',1,'2026-12-15 16:51:17.818','2026-12-16 16:51:17.818'),('0ffb629c3055823ef708edbf96bbb3be9a7bd252f927a5b100261b67766f8aa0',1,'2026-12-15 17:06:14.369','2026-12-16 17:06:14.369'),('15197bb1888d89030ebd1cad2f794fb55d7a16e966d7e9e9df793f604f311960',1,'2026-12-15 16:41:45.895','2026-12-16 16:41:45.895'),('1648bbdc94bd239fe09e4de3c19c3d3c32ff8f7b645aef2472fb9f3f6857091f',1,'2026-12-16 20:12:12.364','2026-12-17 20:12:12.364'),('19cc5ac5e3121f92cbcd104b2042e5f868c102f4d313ab5b0acbc8bbfa8a086e',1,'2026-12-16 19:40:26.965','2026-12-17 19:40:26.965'),('2300f29a0cc65b1be90138966ee76fbe9e0e6b59a2684b00a788dad94dd4ca1e',1,'2026-12-15 17:04:44.961','2026-12-16 17:04:44.961'),('38b1625b8711901266ea3afaea372a2ca354cdbd5ddcd329adf63837d249ee15',1,'2026-12-15 16:48:00.020','2026-12-16 16:48:00.020'),('3bec042ba7f6076d865fa4ea2716fd4ee303a63b8386066798ffc20f17c24694',1,'2026-12-15 22:17:20.529','2026-12-16 22:17:20.529'),('428d58652c3d4e665b2ce9f4473403e1e4a923c3a88ac5ccb40aa05d90b01bc2',1,'2026-12-15 22:18:46.896','2026-12-16 22:18:46.896'),('49f492270a6f2ce30c062a5b3ccf9c9484d0aafcdad4da30be0ad7a7c3c29a96',1,'2026-12-15 16:41:37.370','2026-12-16 16:41:37.370'),('4a2279e17a9950ecd710803ee962d645f580e7808159779eb1e352e93e6c9657',1,'2026-12-16 20:11:13.696','2026-12-17 20:11:13.696'),('4a9f7784792f08ddd8459341c8b9874cd12cdb5518f399101915b91b86d73665',1,'2026-12-15 17:02:05.211','2026-12-16 17:02:05.211'),('4ce83e47ea16a1439df29f875c29fe0c31694bb2e367966522008be767f842d3',1,'2026-12-15 16:53:23.462','2026-12-16 16:53:23.462'),('4f55e63fbec5cfb578f0ee7093861a8fd4f79e32f3697f80808d3fbd11f47cd8',1,'2026-12-15 17:02:18.279','2026-12-16 17:02:18.279'),('578d68eb852014aad2c6ed253aca43ae76ddd2b126fa697675fa6dfd45a5f81a',1,'2026-12-15 16:41:42.013','2026-12-16 16:41:42.013'),('5aa5de51d2165b1d72e6c8e722ab2d069f8517461a6cc01433d0997d1572a0da',1,'2026-12-15 16:30:30.212','2026-12-16 16:30:30.212'),('67074b549cbe1bcfff92d7712fdeb0da92de96f9a46140bfd7fe78f8620576ff',1,'2026-12-15 16:42:06.012','2026-12-16 16:42:06.012'),('69f05489e1395e96803b35bf8fff0b09045e74fd07fb66588b2f666762a54f88',1,'2026-12-15 22:28:34.592','2026-12-16 22:28:34.592'),('71269caba2f6b782428cec5455262dbced73fa108b9b3b1a828e81359cf79835',1,'2026-12-15 16:40:28.658','2026-12-16 16:40:28.658'),('71bf11b48d40448d5d8480bdc9a88f63c6fdbddf1273ffa9a7f474805e347689',1,'2026-12-15 22:16:12.464','2026-12-16 22:16:12.464'),('7b03cc7845f33d3dc2c4935b20a5bdd08cc2d20c732421b48eb3a956ab0ba5a7',1,'2026-12-15 16:49:22.161','2026-12-16 16:49:22.161'),('7ce3e53d393c1bf96997b7b855b7ae4244c51e4f981e223893494f21cf8babad',1,'2026-12-15 16:48:29.012','2026-12-16 16:48:29.012'),('7e3a6b7f785028f05d8eb6dbfd807480547cedce9634a3dd0eddc02781bc040c',1,'2026-12-15 16:55:32.724','2026-12-16 16:55:32.724'),('959928534c82eb30e7aaefa5cd561326025e3a577ca33f2788fcb6e1f2ab43b1',1,'2026-12-15 16:41:24.352','2026-12-16 16:41:24.352'),('97c8abc7b2e1f3ae9c359596b058b86ad18a19611c1219c02eaf96693c03078e',1,'2026-12-16 19:13:45.961','2026-12-17 19:13:45.961'),('9bdbd4f59f79c58a1a08e111b458670ce6519cee4c8fa017f79148df70c096c5',1,'2026-12-16 20:11:30.613','2026-12-17 20:11:30.613'),('a0d52ea80a4e8ea4114c5aaac28f70c85ea27a55721607d7ac077efad10b439e',1,'2026-12-16 14:56:17.155','2026-12-17 14:56:17.155'),('a7c80a4ee74781ff920360b86c7ed112cee57e827896bdbedc8069793c3c471b',1,'2026-12-15 16:42:19.073','2026-12-16 16:42:19.073'),('a8e5a6b3112f8f5d94b4a53040396d86b83bdb904b7b5864ef37be8cb7e468fa',1,'2026-12-15 16:45:47.264','2026-12-16 16:45:47.264'),('b7da148ec03baa6034235f234e891bb6b446b0a3d0f647cea70b1f44a744d6bb',1,'2026-12-15 16:40:46.578','2026-12-16 16:40:46.578'),('b96513e50426173a36e447c7ef62a771506a25347829a8ffa03559fd95f4bf5b',1,'2026-12-15 16:49:43.662','2026-12-16 16:49:43.662'),('ba130a6208a72cb0d18f2db7c0555643709c027cc5a79db3b35140e1b8c757af',1,'2026-12-15 16:29:58.809','2026-12-16 16:29:58.809'),('bb493b299972d2fcb138d2c5c376150244de3bb28f7381d0d01f43fbcc6bdb8e',1,'2026-12-16 19:13:17.681','2026-12-17 19:13:17.681'),('bc1531d4101c930ca2451286a415719c69c64f00d6362da410fe0989c1841fa3',1,'2026-12-16 19:41:33.810','2026-12-17 19:41:33.810'),('bc73e7149bf1dc4f344af84c7185c0b302712bff5c00d61cc99a984fa4de6d1d',1,'2026-12-16 19:49:13.913','2026-12-17 19:49:13.913'),('caa28f79f59c7eaf543c46270b9b8372ff88d20dd51c4e5b825d5d78f5753784',1,'2026-12-16 20:10:20.701','2026-12-17 20:10:20.701'),('ccc8776b43129c544b4471031a1068611d068a4fb0372951c82d1a8af09bd300',1,'2026-12-15 16:53:22.379','2026-12-16 16:53:22.379'),('d0f507516e80734edd77d6137c78beb4b3776e86b5aa854781b3f0da42188653',1,'2026-12-15 16:42:55.657','2026-12-16 16:42:55.657'),('d4cecf6f9bd70788ea07b7ef83c4352f4567a4e71384fc42eaee3dd83a51a0ab',1,'2026-12-15 16:49:50.265','2026-12-16 16:49:50.265'),('da50baeec22fbe2ec24d0da974e12fd0ba8b599abb8450f9b0d73df738fdb599',1,'2026-12-15 21:58:29.985','2026-12-16 21:58:29.985'),('dce2ae4be255a78c6cb0f007befb48f606bd4e53138678da04700c2aec75a4a3',1,'2026-12-15 17:05:25.186','2026-12-16 17:05:25.186'),('e2fde3d110a9de881f05d97065ab3a2686dd1911a72d94623ba70912810ccc5d',1,'2026-12-16 19:13:34.808','2026-12-17 19:13:34.808'),('e6def46567d38e54a00a0357526199c4a51cc370e1f681220008028f82110f65',1,'2026-12-15 17:01:14.195','2026-12-16 17:01:14.195'),('ec4e17d81ec6f7124c0c27cde90d5fcd058a31038e06251fab990cd6f87b0399',1,'2026-12-16 20:11:43.113','2026-12-17 20:11:43.113'),('f095bc0347d1fe1798237501b5545e59209f1546c3c8f74118bf20af16974dcd',1,'2026-12-16 19:50:00.600','2026-12-17 19:50:00.600'),('f13c9a9ad9b3de60a1f6aa55a314ef1cac20d72ee98487547879bc4a1a3c4c78',1,'2026-12-16 20:12:36.080','2026-12-17 20:12:36.080'),('f2878ab57ccedd62f5b13f51c8ae390f159c59de7251898d4facbaa4727e1571',1,'2026-12-15 16:49:16.630','2026-12-16 16:49:16.630');
/*!40000 ALTER TABLE `admin_session` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `content_report`
--

DROP TABLE IF EXISTS `content_report`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `content_report` (
  `id` bigint(20) unsigned NOT NULL AUTO_INCREMENT,
  `target_type` varchar(10) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT 'POST 或 COMMENT',
  `post_id` bigint(20) unsigned NOT NULL,
  `comment_id` bigint(20) unsigned DEFAULT NULL,
  `reporter_id` bigint(20) unsigned NOT NULL,
  `reason` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL,
  `detail` varchar(300) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `status` varchar(20) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING/RESOLVED/IGNORED',
  `created_at` datetime(3) NOT NULL,
  `handled_at` datetime(3) DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_report_status` (`status`,`created_at`),
  KEY `idx_report_reporter` (`reporter_id`)
) ENGINE=InnoDB AUTO_INCREMENT=4 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='帖子/评论举报';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `content_report`
--

LOCK TABLES `content_report` WRITE;
/*!40000 ALTER TABLE `content_report` DISABLE KEYS */;
INSERT INTO `content_report` VALUES (1,'POST',1,NULL,1,'垃圾广告','测试举报帖子','PENDING','2026-12-15 22:16:12.650',NULL),(2,'COMMENT',1,2,1,'人身攻击',NULL,'RESOLVED','2026-12-15 22:16:12.669','2026-12-15 22:16:12.701'),(3,'COMMENT',1,1,2,'其他','测试评论举报：内容与主题无关','RESOLVED','2026-12-15 22:18:04.342','2026-12-15 22:18:48.882');
/*!40000 ALTER TABLE `content_report` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `customer_account`
--

DROP TABLE IF EXISTS `customer_account`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `customer_account` (
  `id` bigint(20) unsigned NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `customer_no` varchar(20) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '客户编号',
  `customer_name` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '客户姓名（虚构）',
  `login_name` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '登录账号',
  `password_hash` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '密码哈希，格式 pbkdf2_sha256$迭代次数$盐$哈希值',
  `role` varchar(20) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '角色：普通用户/甲方评审人员/乙方开发人员',
  `email` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '邮箱（演示）',
  `phone` varchar(20) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '手机号（演示）',
  `wallet_address` char(42) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '绑定的钱包地址（本地链演示地址）',
  `status` tinyint(4) NOT NULL DEFAULT '1' COMMENT '状态：1启用，0禁用',
  `last_login_at` datetime DEFAULT NULL COMMENT '最近登录时间',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_customer_no` (`customer_no`),
  UNIQUE KEY `uk_login_name` (`login_name`),
  UNIQUE KEY `uk_wallet_address` (`wallet_address`),
  KEY `idx_role_status` (`role`,`status`)
) ENGINE=InnoDB AUTO_INCREMENT=26 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='客户账户表（项目演示数据）';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `customer_account`
--

LOCK TABLES `customer_account` WRITE;
/*!40000 ALTER TABLE `customer_account` DISABLE KEYS */;
INSERT INTO `customer_account` VALUES (1,'CUST-2026-0001','张伟','zhangwei','','普通用户','zhangwei@demo.example','13800000001','0xb2ea50ed8e288334566366af63d927436946714e',1,'2026-12-16 20:09:41','2026-11-18 09:37:00','2026-12-16 20:09:41'),(2,'CUST-2026-0002','李娜','lina','','普通用户','lina@demo.example','13800000002','0xf915d22df3ce7c617a9417ae99057e052aeef4ea',1,'2026-12-16 20:13:19','2026-11-19 09:44:00','2026-12-16 20:13:18'),(3,'CUST-2026-0003','王强','wangqiang','','普通用户','wangqiang@demo.example','13800000003','0xd90a035bed59ebbdb73b47c666c37877d3cab063',1,'2026-12-15 21:57:01','2026-11-20 09:51:00','2026-12-15 21:57:00'),(4,'CUST-2026-0004','刘洋','liuyang','','普通用户','liuyang@demo.example','13800000004','0xf713802a42f2d0ceb760be1ac779f08158d68735',1,'2026-12-15 16:29:50','2026-11-21 09:58:00','2026-12-15 16:29:49'),(5,'CUST-2026-0005','陈静','chenjing','','普通用户','chenjing@demo.example','13800000005','0xd6551d5f34a8d5dfa1fff2f9d61ca4e33c1862a5',1,'2026-12-15 16:29:50','2026-11-22 10:05:00','2026-12-15 16:29:49'),(6,'CUST-2026-0006','杨帆','yangfan','','普通用户','yangfan@demo.example','13800000006','0x29f21f5176be532c00e4633f017b144eb8e47043',1,'2026-12-15 16:29:50','2026-11-23 10:12:00','2026-12-15 16:29:49'),(7,'CUST-2026-0007','赵敏','zhaomin','','普通用户','zhaomin@demo.example','13800000007','0xc4dd86cb9c792783c302f94b07e92af318d50076',1,'2026-12-15 16:29:50','2026-11-24 10:19:00','2026-12-15 16:29:49'),(8,'CUST-2026-0008','黄磊','huanglei','','普通用户','huanglei@demo.example','13800000008','0x4c3e9b4cfc7af1257298b98d23efe657e460cc3a',1,'2026-12-15 16:29:50','2026-11-25 10:26:00','2026-12-15 16:29:49'),(9,'CUST-2026-0009','周婷','zhouting','','普通用户','zhouting@demo.example','13800000009','0x69782da7e52b8aeaac18106607e6c803b769d92f',1,'2026-12-15 16:29:50','2026-11-26 10:33:00','2026-12-15 16:29:49'),(10,'CUST-2026-0010','吴昊','wuhao','','普通用户','wuhao@demo.example','13800000010','0x411279b9e0dbc73345c5bf0961d5ed0d2004db02',1,'2026-12-15 16:29:50','2026-11-27 10:40:00','2026-12-15 16:29:49'),(11,'CUST-2026-0011','徐丽','xuli','','普通用户','xuli@demo.example','13800000011','0xb491d35c8a8d307d84d6dbc9035f461b335aee52',1,'2026-12-15 16:29:50','2026-11-28 10:47:00','2026-12-15 16:29:49'),(12,'CUST-2026-0012','孙浩','sunhao','','普通用户','sunhao@demo.example','13800000012','0xb690b19c1dc572166ea034283b48e680b4da1057',1,'2026-12-15 16:29:50','2026-11-29 10:54:00','2026-12-15 16:29:49'),(13,'CUST-2026-0013','马倩','maqian','','普通用户','maqian@demo.example','13800000013','0x985fd89dfe453ecf43cd3f1006a72bf805e210d3',1,'2026-12-15 16:29:50','2026-11-30 11:01:00','2026-12-15 16:29:49'),(14,'CUST-2026-0014','朱鹏','zhupeng','','普通用户','zhupeng@demo.example','13800000014','0x6321c8b1d6d909dc4506329f53f4f2b3724becdc',1,'2026-12-15 16:29:50','2026-12-01 11:08:00','2026-12-15 16:29:49'),(15,'CUST-2026-0015','胡雪','huxue','','普通用户','huxue@demo.example','13800000015','0xed892725efc41a337a762455e64d4628fda11671',1,'2026-12-15 16:29:50','2026-12-02 11:15:00','2026-12-15 16:29:49'),(16,'CUST-2026-0016','郑翰林','reviewer01','','甲方评审人员','reviewer01@demo.example','13800000016','0x8b7107730347deb8bca8ffd6ebe9cd234c71ec1f',1,'2026-12-15 16:29:50','2026-12-03 11:22:00','2026-12-15 16:29:49'),(17,'CUST-2026-0017','何思远','reviewer02','','甲方评审人员','reviewer02@demo.example','13800000017','0x5514e1f7b2fc2848862e10516a159f66b5f8d547',1,'2026-12-15 16:29:50','2026-12-04 11:29:00','2026-12-15 16:29:49'),(18,'CUST-2026-0018','林晓雯','reviewer03','','甲方评审人员','reviewer03@demo.example','13800000018','0x1739a282df3210c57ae8bd829afc03370f0daa13',1,'2026-12-15 17:05:46','2026-12-05 11:36:00','2026-12-15 17:05:46'),(19,'CUST-2026-0019','罗天宇','dev01','','乙方开发人员','dev01@demo.example','13800000019','0xc975781e964b433b722a57930e747bbe236869d4',1,'2026-12-15 16:29:50','2026-12-06 11:43:00','2026-12-15 16:29:49'),(20,'CUST-2026-0020','秦子昂','wallet_CUST-2026-0020','','乙方开发人员','dev02@demo.example','13800000020','0x91504622d1e4a5f1bb81c980db714a134d5ff861',1,'2026-12-15 16:29:50','2026-12-07 11:50:00','2026-12-15 16:29:59'),(24,'CUST-2026-0021','李佳炜','wl_CUST-2026-0021','','普通用户','','',NULL,1,NULL,'2026-12-15 16:56:49','2026-12-15 16:56:49'),(25,'SYS-ADMIN','系统管理员','sys_admin','','管理员','','','0xf39fd6e51aad88f6f4ce6ab8827279cfffb92266',1,NULL,'2026-12-15 17:01:21','2026-12-15 17:01:21');
/*!40000 ALTER TABLE `customer_account` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `customer_whitelist`
--

DROP TABLE IF EXISTS `customer_whitelist`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `customer_whitelist` (
  `id` bigint(20) unsigned NOT NULL AUTO_INCREMENT,
  `customer_id` bigint(20) unsigned NOT NULL COMMENT '对应 customer_account.id',
  `customer_name` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '白名单姓名，注册时必须一致',
  `invite_code` varchar(40) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '邀请码',
  `registered` tinyint(4) NOT NULL DEFAULT '0' COMMENT '0未注册 1已注册',
  `registered_at` datetime(3) DEFAULT NULL,
  `created_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_wl_customer` (`customer_id`),
  UNIQUE KEY `uk_wl_name` (`customer_name`),
  KEY `idx_wl_invite` (`invite_code`)
) ENGINE=InnoDB AUTO_INCREMENT=36 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='注册白名单';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `customer_whitelist`
--

LOCK TABLES `customer_whitelist` WRITE;
/*!40000 ALTER TABLE `customer_whitelist` DISABLE KEYS */;
INSERT INTO `customer_whitelist` VALUES (1,1,'张伟','admin',1,'2026-12-15 16:29:49.427','2026-12-15 16:05:20.552'),(2,2,'李娜','admin',1,'2026-12-15 16:29:49.476','2026-12-15 16:05:20.552'),(3,3,'王强','admin',1,'2026-12-15 16:29:49.492','2026-12-15 16:05:20.552'),(4,4,'刘洋','admin',1,'2026-12-15 16:29:49.507','2026-12-15 16:05:20.552'),(5,5,'陈静','admin',1,'2026-12-15 16:29:49.523','2026-12-15 16:05:20.552'),(6,6,'杨帆','admin',1,'2026-12-15 16:29:49.541','2026-12-15 16:05:20.552'),(7,7,'赵敏','admin',1,'2026-12-15 16:29:49.556','2026-12-15 16:05:20.552'),(8,8,'黄磊','admin',1,'2026-12-15 16:29:49.572','2026-12-15 16:05:20.552'),(9,9,'周婷','admin',1,'2026-12-15 16:29:49.587','2026-12-15 16:05:20.552'),(10,10,'吴昊','admin',1,'2026-12-15 16:29:49.605','2026-12-15 16:05:20.552'),(11,11,'徐丽','admin',1,'2026-12-15 16:29:49.620','2026-12-15 16:05:20.552'),(12,12,'孙浩','admin',1,'2026-12-15 16:29:49.636','2026-12-15 16:05:20.552'),(13,13,'马倩','admin',1,'2026-12-15 16:29:49.649','2026-12-15 16:05:20.552'),(14,14,'朱鹏','admin',1,'2026-12-15 16:29:49.664','2026-12-15 16:05:20.552'),(15,15,'胡雪','admin',1,'2026-12-15 16:29:49.679','2026-12-15 16:05:20.552'),(16,16,'郑翰林','admin',1,'2026-12-15 16:29:49.695','2026-12-15 16:05:20.552'),(17,17,'何思远','admin',1,'2026-12-15 16:29:49.711','2026-12-15 16:05:20.552'),(18,18,'林晓雯','admin',1,'2026-12-15 16:29:49.724','2026-12-15 16:05:20.552'),(19,19,'罗天宇','admin',1,'2026-12-15 16:29:49.738','2026-12-15 16:05:20.552'),(20,20,'秦子昂','admin',1,'2026-12-15 16:29:49.751','2026-12-15 16:05:20.552'),(35,24,'李佳炜','admin',0,NULL,'2026-12-15 16:56:49.734');
/*!40000 ALTER TABLE `customer_whitelist` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `direct_message`
--

DROP TABLE IF EXISTS `direct_message`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `direct_message` (
  `id` bigint(20) unsigned NOT NULL AUTO_INCREMENT COMMENT '私信ID',
  `sender_id` bigint(20) unsigned NOT NULL COMMENT '发送人 customer_account.id',
  `receiver_id` bigint(20) unsigned NOT NULL COMMENT '接收人 customer_account.id',
  `content` text COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '私信内容，UTF-8 不超过 500 字节',
  `created_at` datetime(3) NOT NULL COMMENT '发送时间',
  `read_at` datetime(3) DEFAULT NULL COMMENT '接收人已读时间，未读为 NULL',
  PRIMARY KEY (`id`),
  KEY `idx_dm_pair` (`sender_id`,`receiver_id`,`created_at`),
  KEY `idx_dm_receiver_unread` (`receiver_id`,`read_at`)
) ENGINE=InnoDB AUTO_INCREMENT=8 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='私信表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `direct_message`
--

LOCK TABLES `direct_message` WRITE;
/*!40000 ALTER TABLE `direct_message` DISABLE KEYS */;
INSERT INTO `direct_message` VALUES (1,1,2,'李娜，下午有空一起看看评论区的交互吗？','2026-12-15 10:25:00.000','2026-12-15 10:26:00.000'),(2,2,1,'刚看到你的帖子，回复通知这个点挺实用。','2026-12-15 10:40:00.000',NULL),(3,3,1,'你那边主页的消息入口做好了吗？','2026-12-15 10:46:00.000',NULL),(4,6,1,'周末学习打卡那条帖子我评论了，有空回一下。','2026-12-15 10:52:00.000',NULL),(6,1,10,'11','2026-12-15 16:35:10.138',NULL),(7,1,10,'你好啊','2026-12-16 19:52:08.972',NULL);
/*!40000 ALTER TABLE `direct_message` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `feedback`
--

DROP TABLE IF EXISTS `feedback`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `feedback` (
  `id` bigint(20) unsigned NOT NULL AUTO_INCREMENT,
  `user_id` bigint(20) unsigned NOT NULL,
  `content` varchar(1000) COLLATE utf8mb4_unicode_ci NOT NULL,
  `contact` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `status` varchar(20) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING/REPLIED',
  `admin_reply` varchar(1000) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `replied_at` datetime(3) DEFAULT NULL,
  `created_at` datetime(3) NOT NULL,
  `updated_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  KEY `idx_feedback_user` (`user_id`,`created_at`),
  KEY `idx_feedback_status` (`status`,`created_at`)
) ENGINE=InnoDB AUTO_INCREMENT=3 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户意见反馈';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `feedback`
--

LOCK TABLES `feedback` WRITE;
/*!40000 ALTER TABLE `feedback` DISABLE KEYS */;
INSERT INTO `feedback` VALUES (1,1,'希望帖子列表增加按点赞数排序的功能，方便查看优质内容。','zhangwei@example.com','REPLIED','感谢建议，我们会在后续版本考虑加入按点赞数排序。','2026-12-15 22:16:12.716','2026-12-15 22:16:12.678','2026-12-15 22:16:12.716'),(2,2,'希望增加夜间模式和按点赞数排序，方便晚上浏览优质帖子。','lina@example.com','REPLIED','感谢建议，夜间模式已列入下个迭代计划，点赞排序也会一并评估。','2026-12-15 22:18:50.284','2026-12-15 22:18:45.603','2026-12-15 22:18:50.284');
/*!40000 ALTER TABLE `feedback` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `login_nonce`
--

DROP TABLE IF EXISTS `login_nonce`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `login_nonce` (
  `id` bigint(20) unsigned NOT NULL AUTO_INCREMENT,
  `wallet_address` char(42) COLLATE utf8mb4_unicode_ci NOT NULL,
  `nonce` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL,
  `message` varchar(500) COLLATE utf8mb4_unicode_ci NOT NULL,
  `expires_at` datetime(3) NOT NULL,
  `used` tinyint(4) NOT NULL DEFAULT '0',
  `created_at` datetime(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (`id`),
  KEY `idx_nonce_wallet` (`wallet_address`,`used`,`expires_at`)
) ENGINE=InnoDB AUTO_INCREMENT=25 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='钱包登录随机消息';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `login_nonce`
--

LOCK TABLES `login_nonce` WRITE;
/*!40000 ALTER TABLE `login_nonce` DISABLE KEYS */;
INSERT INTO `login_nonce` VALUES (1,'0xb2ea50ed8e288334566366af63d927436946714e','cb7663578eb635dd2513a61c494e5948','链上社区论坛登录\n钱包地址：0xb2ea50ed8e288334566366af63d927436946714e\n随机码：cb7663578eb635dd2513a61c494e5948\n签发时间：2026-12-15 16:30:19','2026-12-15 16:35:19.132',1,'2026-12-15 16:30:19.132'),(2,'0xb2ea50ed8e288334566366af63d927436946714e','fc2697d6b8600c3d237baf34d3d7ad3d','链上社区论坛登录\n钱包地址：0xb2ea50ed8e288334566366af63d927436946714e\n随机码：fc2697d6b8600c3d237baf34d3d7ad3d\n签发时间：2026-12-15 16:34:54','2026-12-15 16:39:54.881',1,'2026-12-15 16:34:54.881'),(3,'0x1739a282df3210c57ae8bd829afc03370f0daa13','b3d26196319fd5a6ca7da7e617feeb73','链上社区论坛登录\n钱包地址：0x1739a282df3210c57ae8bd829afc03370f0daa13\n随机码：b3d26196319fd5a6ca7da7e617feeb73\n签发时间：2026-12-15 16:40:57','2026-12-15 16:45:57.138',1,'2026-12-15 16:40:57.138'),(4,'0x1739a282df3210c57ae8bd829afc03370f0daa13','e81bf4557ba1ed6773cddd2b188fcad4','链上社区论坛登录\n钱包地址：0x1739a282df3210c57ae8bd829afc03370f0daa13\n随机码：e81bf4557ba1ed6773cddd2b188fcad4\n签发时间：2026-12-15 16:52:05','2026-12-15 16:57:05.361',1,'2026-12-15 16:52:05.361'),(5,'0x1739a282df3210c57ae8bd829afc03370f0daa13','1622acced525142a2a704e80df727c98','链上社区论坛登录\n钱包地址：0x1739a282df3210c57ae8bd829afc03370f0daa13\n随机码：1622acced525142a2a704e80df727c98\n签发时间：2026-12-15 16:52:59','2026-12-15 16:57:59.868',1,'2026-12-15 16:52:59.868'),(6,'0x1739a282df3210c57ae8bd829afc03370f0daa13','cd540cdbad795a13c3f884ae045093fb','链上社区论坛登录\n钱包地址：0x1739a282df3210c57ae8bd829afc03370f0daa13\n随机码：cd540cdbad795a13c3f884ae045093fb\n签发时间：2026-12-15 16:53:54','2026-12-15 16:58:54.510',1,'2026-12-15 16:53:54.510'),(7,'0x1739a282df3210c57ae8bd829afc03370f0daa13','71555f78fd44a17afa7b09e0e14bf320','链上社区论坛登录\n钱包地址：0x1739a282df3210c57ae8bd829afc03370f0daa13\n随机码：71555f78fd44a17afa7b09e0e14bf320\n签发时间：2026-12-15 17:05:03','2026-12-15 17:10:03.441',1,'2026-12-15 17:05:03.441'),(8,'0x1739a282df3210c57ae8bd829afc03370f0daa13','a2d1d4a6ad6e7832082affc96a569d7e','链上社区论坛登录\n钱包地址：0x1739a282df3210c57ae8bd829afc03370f0daa13\n随机码：a2d1d4a6ad6e7832082affc96a569d7e\n签发时间：2026-12-15 17:05:46','2026-12-15 17:10:46.464',1,'2026-12-15 17:05:46.464'),(9,'0xf915d22df3ce7c617a9417ae99057e052aeef4ea','d6bf5122259591af0289b44ec09c12a3','链上社区论坛登录\n钱包地址：0xf915d22df3ce7c617a9417ae99057e052aeef4ea\n随机码：d6bf5122259591af0289b44ec09c12a3\n签发时间：2026-12-15 17:06:04','2026-12-15 17:11:04.742',1,'2026-12-15 17:06:04.742'),(10,'0xf915d22df3ce7c617a9417ae99057e052aeef4ea','2c4412a920d3ed2a0cead25fc22fbbaf','链上社区论坛登录\n钱包地址：0xf915d22df3ce7c617a9417ae99057e052aeef4ea\n随机码：2c4412a920d3ed2a0cead25fc22fbbaf\n签发时间：2026-12-15 21:55:13','2026-12-15 22:00:13.380',1,'2026-12-15 21:55:13.380'),(11,'0xd90a035bed59ebbdb73b47c666c37877d3cab063','ed5b67f616f15b04723063d64391cbd3','链上社区论坛登录\n钱包地址：0xd90a035bed59ebbdb73b47c666c37877d3cab063\n随机码：ed5b67f616f15b04723063d64391cbd3\n签发时间：2026-12-15 21:57:00','2026-12-15 22:02:00.598',1,'2026-12-15 21:57:00.598'),(12,'0xb2ea50ed8e288334566366af63d927436946714e','d9a9b8bde1dc6c60c6476114b6450f76','链上社区论坛登录\n钱包地址：0xb2ea50ed8e288334566366af63d927436946714e\n随机码：d9a9b8bde1dc6c60c6476114b6450f76\n签发时间：2026-12-15 22:00:49','2026-12-15 22:05:49.961',1,'2026-12-15 22:00:49.961'),(13,'0xb2ea50ed8e288334566366af63d927436946714e','60f469912f69534d9ad4364b95c79b06','链上社区论坛登录\n钱包地址：0xb2ea50ed8e288334566366af63d927436946714e\n随机码：60f469912f69534d9ad4364b95c79b06\n签发时间：2026-12-15 22:16:12','2026-12-15 22:21:12.615',1,'2026-12-15 22:16:12.615'),(14,'0xf915d22df3ce7c617a9417ae99057e052aeef4ea','964b64bc9fc3e092feede79fb8fc5cf7','链上社区论坛登录\n钱包地址：0xf915d22df3ce7c617a9417ae99057e052aeef4ea\n随机码：964b64bc9fc3e092feede79fb8fc5cf7\n签发时间：2026-12-15 22:17:58','2026-12-15 22:22:58.847',1,'2026-12-15 22:17:58.847'),(15,'0xf915d22df3ce7c617a9417ae99057e052aeef4ea','75c31749fbea5c0e64c13bd4a3b35673','链上社区论坛登录\n钱包地址：0xf915d22df3ce7c617a9417ae99057e052aeef4ea\n随机码：75c31749fbea5c0e64c13bd4a3b35673\n签发时间：2026-12-15 22:18:41','2026-12-15 22:23:41.779',1,'2026-12-15 22:18:41.779'),(16,'0xb2ea50ed8e288334566366af63d927436946714e','1c9f21f1076aeb81d730d3e9d74e1de4','链上社区论坛登录\n钱包地址：0xb2ea50ed8e288334566366af63d927436946714e\n随机码：1c9f21f1076aeb81d730d3e9d74e1de4\n签发时间：2026-12-16 19:43:16','2026-12-16 19:48:16.042',1,'2026-12-16 19:43:16.042'),(17,'0xb2ea50ed8e288334566366af63d927436946714e','e6c25ae347b8867257a4f13ab95c5eb2','链上社区论坛登录\n钱包地址：0xb2ea50ed8e288334566366af63d927436946714e\n随机码：e6c25ae347b8867257a4f13ab95c5eb2\n签发时间：2026-12-16 19:43:43','2026-12-16 19:48:43.998',1,'2026-12-16 19:43:43.998'),(18,'0xb2ea50ed8e288334566366af63d927436946714e','68d11a952d313fd5997298e8d74097f5','链上社区论坛登录\n钱包地址：0xb2ea50ed8e288334566366af63d927436946714e\n随机码：68d11a952d313fd5997298e8d74097f5\n签发时间：2026-12-16 19:44:23','2026-12-16 19:49:23.183',1,'2026-12-16 19:44:23.183'),(19,'0xb2ea50ed8e288334566366af63d927436946714e','58208ebef8afcac045904e902e54a5bc','链上社区论坛登录\n钱包地址：0xb2ea50ed8e288334566366af63d927436946714e\n随机码：58208ebef8afcac045904e902e54a5bc\n签发时间：2026-12-16 19:51:29','2026-12-16 19:56:29.534',1,'2026-12-16 19:51:29.534'),(20,'0xb2ea50ed8e288334566366af63d927436946714e','1df7dcf874f482407af185f4d6a08aa3','链上社区论坛登录\n钱包地址：0xb2ea50ed8e288334566366af63d927436946714e\n随机码：1df7dcf874f482407af185f4d6a08aa3\n签发时间：2026-12-16 19:53:57','2026-12-16 19:58:57.446',1,'2026-12-16 19:53:57.446'),(21,'0xb2ea50ed8e288334566366af63d927436946714e','554be917e672ea16af3eaf1da43d59d9','链上社区论坛登录\n钱包地址：0xb2ea50ed8e288334566366af63d927436946714e\n随机码：554be917e672ea16af3eaf1da43d59d9\n签发时间：2026-12-16 20:03:20','2026-12-16 20:08:20.250',1,'2026-12-16 20:03:20.250'),(22,'0xb2ea50ed8e288334566366af63d927436946714e','afb4d1e1affc372ce97e1bb9ceb6ce1b','链上社区论坛登录\n钱包地址：0xb2ea50ed8e288334566366af63d927436946714e\n随机码：afb4d1e1affc372ce97e1bb9ceb6ce1b\n签发时间：2026-12-16 20:09:41','2026-12-16 20:14:41.222',1,'2026-12-16 20:09:41.222'),(23,'0xf915d22df3ce7c617a9417ae99057e052aeef4ea','6ce67f85b64ac4eabe537148e6e3b7b2','链上社区论坛登录\n钱包地址：0xf915d22df3ce7c617a9417ae99057e052aeef4ea\n随机码：6ce67f85b64ac4eabe537148e6e3b7b2\n签发时间：2026-12-16 20:13:04','2026-12-16 20:18:04.985',1,'2026-12-16 20:13:04.985'),(24,'0xf915d22df3ce7c617a9417ae99057e052aeef4ea','4dff292d51b82af8e1f7a04d621a1c55','链上社区论坛登录\n钱包地址：0xf915d22df3ce7c617a9417ae99057e052aeef4ea\n随机码：4dff292d51b82af8e1f7a04d621a1c55\n签发时间：2026-12-16 20:13:18','2026-12-16 20:18:18.914',1,'2026-12-16 20:13:18.914');
/*!40000 ALTER TABLE `login_nonce` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `reply_notification`
--

DROP TABLE IF EXISTS `reply_notification`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `reply_notification` (
  `id` bigint(20) unsigned NOT NULL AUTO_INCREMENT COMMENT '通知ID',
  `user_id` bigint(20) unsigned NOT NULL COMMENT '接收人：帖子作者或被回复评论作者',
  `actor_id` bigint(20) unsigned NOT NULL COMMENT '触发人，评论作者',
  `post_id` bigint(20) unsigned NOT NULL COMMENT '被评论的帖子',
  `comment_id` bigint(20) unsigned NOT NULL COMMENT '评论ID',
  `kind` varchar(20) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'POST_COMMENT' COMMENT '通知类型：POST_COMMENT 帖子被评论 / COMMENT_REPLY 评论被回复',
  `post_title` varchar(200) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `comment_content` text COLLATE utf8mb4_unicode_ci,
  `created_at` datetime(3) NOT NULL COMMENT '发生时间',
  `read_at` datetime(3) DEFAULT NULL COMMENT '已读时间，未读为 NULL',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_rn_user_comment` (`user_id`,`comment_id`),
  KEY `idx_rn_user` (`user_id`,`read_at`,`created_at`)
) ENGINE=InnoDB AUTO_INCREMENT=42811 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='帖子回复通知表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `reply_notification`
--

LOCK TABLES `reply_notification` WRITE;
/*!40000 ALTER TABLE `reply_notification` DISABLE KEYS */;
INSERT INTO `reply_notification` VALUES (1,1,2,1,1,'POST_COMMENT','智能合约存储帖子与评论的实践记录','上链后每条记录都带交易哈希，核验起来确实直观。','2026-12-15 16:30:39.000',NULL),(2,1,3,1,2,'POST_COMMENT','智能合约存储帖子与评论的实践记录','合约没有改删接口这一点设计得很好，符合不可篡改要求。','2026-12-15 16:30:40.000',NULL),(3,2,1,2,3,'POST_COMMENT','轻量级去中心化论坛系统的迭代计划','管理员后台可以统一改邀请码，演示的时候方便很多。','2026-12-15 16:30:41.000',NULL),(4,3,9,3,4,'POST_COMMENT','Solidity 初学者笔记：struct、mapping 与事件','补充一下，mapping 不能直接遍历，需要额外维护 id 数组。','2026-12-15 16:30:42.000',NULL),(5,4,5,4,5,'POST_COMMENT','本周课程实验安排与自习室推荐','收到，周三下午实验楼 302 见。','2026-12-15 16:30:43.000',NULL),(6,5,7,5,6,'POST_COMMENT','关于本周五项目中期检查的通知','好，我们组会提前把链节点和合约部署好。','2026-12-15 16:30:44.000',NULL),(7,5,8,5,7,'POST_COMMENT','关于本周五项目中期检查的通知','演示时也可以直接打开详情页点核验按钮。','2026-12-15 16:30:45.000',NULL),(8,6,10,6,8,'POST_COMMENT','大家第一台写代码的电脑是什么配置？','我第一台是台式机，开机风扇像拖拉机。','2026-12-15 16:30:46.000',NULL),(9,7,1,7,9,'POST_COMMENT','为什么钱包地址不能当密码用','讲得很清楚，地址公开、私钥签名这两个概念不能混。','2026-12-15 16:30:47.000',NULL),(10,8,6,8,10,'POST_COMMENT','Vue 3 + ethers.js 调用合约踩坑记录','Result 对象这个坑我也踩了，按字段名取值就正常。','2026-12-15 16:30:48.000',NULL),(11,9,12,9,11,'POST_COMMENT','分享一份 Hardhat 本地链常用命令清单','收藏了，hardhat console 确实比翻文档快。','2026-12-15 16:30:49.000',NULL),(12,10,13,10,12,'POST_COMMENT','周末篮球友谊赛报名','报名，算我一个。','2026-12-15 16:30:50.000',NULL),(3195,5,16,5,13,'POST_COMMENT','关于本周五项目中期检查的通知','评审视角：公告通知和置顶功能很实用，演示时也能快速找到重点内容。','2026-12-15 16:41:06.000',NULL),(3196,1,17,1,14,'POST_COMMENT','智能合约存储帖子与评论的实践记录','从验收角度看，交易哈希和核验入口都能现场抽查，符合项目要求。','2026-12-15 16:41:07.000',NULL);
/*!40000 ALTER TABLE `reply_notification` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `user_session`
--

DROP TABLE IF EXISTS `user_session`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!40101 SET character_set_client = utf8 */;
CREATE TABLE `user_session` (
  `token` char(64) COLLATE utf8mb4_unicode_ci NOT NULL,
  `user_id` bigint(20) unsigned NOT NULL,
  `created_at` datetime(3) NOT NULL,
  `expires_at` datetime(3) NOT NULL,
  PRIMARY KEY (`token`),
  KEY `idx_session_user` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='登录会话';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `user_session`
--

LOCK TABLES `user_session` WRITE;
/*!40000 ALTER TABLE `user_session` DISABLE KEYS */;
INSERT INTO `user_session` VALUES ('2c5f4ef1f3fc11b0ee029b03d0866ee9ffd1877e85da6eac4a83c29a0f1a56a4',1,'2026-12-16 20:09:41.236','2026-12-23 20:09:41.236'),('3c197cf69719f54f4974aa479085761c76dadc23c266249c8de0ef2a6b40e6cc',1,'2026-12-16 19:43:16.069','2026-12-23 19:43:16.069'),('45444af861ffda3f6f4a2fff1ba22c00eebd656b5e6fb226b5bbdba6fa5129a4',2,'2026-12-16 20:13:04.997','2026-12-23 20:13:04.997'),('45480c62dfbe6d77d13ace0d428e06efdede762c463a29cbb23b4bfce25ecdd8',2,'2026-12-15 22:17:58.866','2026-12-22 22:17:58.866'),('4e2ed0566bc7d25e4ea50487ace3c989ec63e50d939f33e354ad112fc9784aac',1,'2026-12-16 20:03:20.263','2026-12-23 20:03:20.263'),('5d760e61580c4609774901dbcb246cc23cbaccf6f5ac9ad1b773ae9af2f38e2c',2,'2026-12-16 20:13:18.927','2026-12-23 20:13:18.927'),('7996f65a368b591c36dfe2c932ef67abfab865e20f1893fb1eed2916c6069be7',1,'2026-12-15 22:16:12.631','2026-12-22 22:16:12.631'),('7cff69d055b27c128c2724c9aaea95cacfdf19c9601aac17c160fe722e283ed6',1,'2026-12-16 19:44:23.197','2026-12-23 19:44:23.197'),('86ba779a3c3bbe5553d26e9d9d35bd165476d50998f54c9f337c9b421d59ce75',2,'2026-12-15 22:18:42.028','2026-12-22 22:18:42.028'),('94d93a3f4243be57df09389e3546ba99529b57dfb4a89eeab9f17a3947e25315',1,'2026-12-16 19:43:44.015','2026-12-23 19:43:44.015'),('9c0a68aa1a6f587a3a4c264fb930b174578a6f4775d2bf88ad016d2416ff8e47',1,'2026-12-15 22:00:49.973','2026-12-22 22:00:49.973'),('9de287b989cca568068fe35b3a3770dbed3e5d856124be08708ef4d21a8b5b26',1,'2026-12-15 16:34:54.891','2026-12-22 16:34:54.891'),('a973615637e6a79b84e290d5adf35ae1d219be92f8e6ab97468e60b31d14efe6',3,'2026-12-15 21:57:00.609','2026-12-22 21:57:00.609'),('d078d4d844513c99db761e8418e76eea80774413e35630c276ecf00b90ca9757',1,'2026-12-15 16:30:19.147','2026-12-22 16:30:19.147');
/*!40000 ALTER TABLE `user_session` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Temporary table structure for view `v_message_detail`
--

DROP TABLE IF EXISTS `v_message_detail`;
/*!50001 DROP VIEW IF EXISTS `v_message_detail`*/;
SET @saved_cs_client     = @@character_set_client;
SET character_set_client = utf8;
/*!50001 CREATE VIEW `v_message_detail` AS SELECT 
 1 AS `id`,
 1 AS `sender_id`,
 1 AS `sender_name`,
 1 AS `sender_wallet`,
 1 AS `receiver_id`,
 1 AS `receiver_name`,
 1 AS `receiver_wallet`,
 1 AS `content`,
 1 AS `created_at`,
 1 AS `read_at`*/;
SET character_set_client = @saved_cs_client;

--
-- Dumping events for database 'forum_demo'
--

--
-- Dumping routines for database 'forum_demo'
--

--
-- Current Database: `forum_demo`
--

USE `forum_demo`;

--
-- Final view structure for view `v_message_detail`
--

/*!50001 DROP VIEW IF EXISTS `v_message_detail`*/;
/*!50001 SET @saved_cs_client          = @@character_set_client */;
/*!50001 SET @saved_cs_results         = @@character_set_results */;
/*!50001 SET @saved_col_connection     = @@collation_connection */;
/*!50001 SET character_set_client      = utf8mb4 */;
/*!50001 SET character_set_results     = utf8mb4 */;
/*!50001 SET collation_connection      = utf8mb4_general_ci */;
/*!50001 CREATE ALGORITHM=UNDEFINED */
/*!50013 DEFINER=`root`@`localhost` SQL SECURITY DEFINER */
/*!50001 VIEW `v_message_detail` AS select `m`.`id` AS `id`,`m`.`sender_id` AS `sender_id`,`s`.`customer_name` AS `sender_name`,`s`.`wallet_address` AS `sender_wallet`,`m`.`receiver_id` AS `receiver_id`,`r`.`customer_name` AS `receiver_name`,`r`.`wallet_address` AS `receiver_wallet`,`m`.`content` AS `content`,`m`.`created_at` AS `created_at`,`m`.`read_at` AS `read_at` from ((`direct_message` `m` join `customer_account` `s` on((`s`.`id` = `m`.`sender_id`))) join `customer_account` `r` on((`r`.`id` = `m`.`receiver_id`))) */;
/*!50001 SET character_set_client      = @saved_cs_client */;
/*!50001 SET character_set_results     = @saved_cs_results */;
/*!50001 SET collation_connection      = @saved_col_connection */;
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;

-- Dump completed on 2026-12-16 20:14:44
