USE [master]
GO
/****** Object:  Database [QLBHDTnew]    Script Date: 12/17/2026 9:25:33 PM ******/
CREATE DATABASE [QLBHDTnew]
 CONTAINMENT = NONE
 ON  PRIMARY 
( NAME = N'QLBHDTnew', FILENAME = N'C:\Program Files\Microsoft SQL Server\MSSQL17.SQL2025B\MSSQL\DATA\QLBHDTnew.mdf' , SIZE = 73728KB , MAXSIZE = UNLIMITED, FILEGROWTH = 65536KB )
 LOG ON 
( NAME = N'QLBHDTnew_log', FILENAME = N'C:\Program Files\Microsoft SQL Server\MSSQL17.SQL2025B\MSSQL\DATA\QLBHDTnew_log.ldf' , SIZE = 8192KB , MAXSIZE = 2048GB , FILEGROWTH = 65536KB )
 WITH CATALOG_COLLATION = DATABASE_DEFAULT, LEDGER = OFF
GO
IF (1 = FULLTEXTSERVICEPROPERTY('IsFullTextInstalled'))
begin
EXEC [QLBHDTnew].[dbo].[sp_fulltext_database] @action = 'enable'
end
GO
ALTER DATABASE [QLBHDTnew] SET ANSI_NULL_DEFAULT OFF 
GO
ALTER DATABASE [QLBHDTnew] SET ANSI_NULLS OFF 
GO
ALTER DATABASE [QLBHDTnew] SET ANSI_PADDING OFF 
GO
ALTER DATABASE [QLBHDTnew] SET ANSI_WARNINGS OFF 
GO
ALTER DATABASE [QLBHDTnew] SET ARITHABORT OFF 
GO
ALTER DATABASE [QLBHDTnew] SET AUTO_CLOSE OFF 
GO
ALTER DATABASE [QLBHDTnew] SET AUTO_SHRINK OFF 
GO
ALTER DATABASE [QLBHDTnew] SET AUTO_UPDATE_STATISTICS ON 
GO
ALTER DATABASE [QLBHDTnew] SET CURSOR_CLOSE_ON_COMMIT OFF 
GO
ALTER DATABASE [QLBHDTnew] SET CURSOR_DEFAULT  GLOBAL 
GO
ALTER DATABASE [QLBHDTnew] SET CONCAT_NULL_YIELDS_NULL OFF 
GO
ALTER DATABASE [QLBHDTnew] SET NUMERIC_ROUNDABORT OFF 
GO
ALTER DATABASE [QLBHDTnew] SET QUOTED_IDENTIFIER OFF 
GO
ALTER DATABASE [QLBHDTnew] SET RECURSIVE_TRIGGERS OFF 
GO
ALTER DATABASE [QLBHDTnew] SET  ENABLE_BROKER 
GO
ALTER DATABASE [QLBHDTnew] SET AUTO_UPDATE_STATISTICS_ASYNC OFF 
GO
ALTER DATABASE [QLBHDTnew] SET DATE_CORRELATION_OPTIMIZATION OFF 
GO
ALTER DATABASE [QLBHDTnew] SET TRUSTWORTHY OFF 
GO
ALTER DATABASE [QLBHDTnew] SET ALLOW_SNAPSHOT_ISOLATION OFF 
GO
ALTER DATABASE [QLBHDTnew] SET PARAMETERIZATION SIMPLE 
GO
ALTER DATABASE [QLBHDTnew] SET READ_COMMITTED_SNAPSHOT OFF 
GO
ALTER DATABASE [QLBHDTnew] SET HONOR_BROKER_PRIORITY OFF 
GO
ALTER DATABASE [QLBHDTnew] SET RECOVERY FULL 
GO
ALTER DATABASE [QLBHDTnew] SET  MULTI_USER 
GO
ALTER DATABASE [QLBHDTnew] SET PAGE_VERIFY CHECKSUM  
GO
ALTER DATABASE [QLBHDTnew] SET DB_CHAINING OFF 
GO
ALTER DATABASE [QLBHDTnew] SET FILESTREAM( NON_TRANSACTED_ACCESS = OFF ) 
GO
ALTER DATABASE [QLBHDTnew] SET TARGET_RECOVERY_TIME = 60 SECONDS 
GO
ALTER DATABASE [QLBHDTnew] SET DELAYED_DURABILITY = DISABLED 
GO
ALTER DATABASE [QLBHDTnew] SET ACCELERATED_DATABASE_RECOVERY = OFF  
GO
EXEC sys.sp_db_vardecimal_storage_format N'QLBHDTnew', N'ON'
GO
ALTER DATABASE [QLBHDTnew] SET QUERY_STORE = ON
GO
ALTER DATABASE [QLBHDTnew] SET QUERY_STORE (OPERATION_MODE = READ_WRITE, CLEANUP_POLICY = (STALE_QUERY_THRESHOLD_DAYS = 30), DATA_FLUSH_INTERVAL_SECONDS = 900, INTERVAL_LENGTH_MINUTES = 60, MAX_STORAGE_SIZE_MB = 1000, QUERY_CAPTURE_MODE = AUTO, SIZE_BASED_CLEANUP_MODE = AUTO, MAX_PLANS_PER_QUERY = 200, WAIT_STATS_CAPTURE_MODE = ON)
GO
USE [QLBHDTnew]
GO
/****** Object:  Table [dbo].[Categories]    Script Date: 12/17/2026 9:25:34 PM ******/
SET ANSI_NULLS ON
GO
SET QUOTED_IDENTIFIER ON
GO
CREATE TABLE [dbo].[Categories](
	[category_id] [int] IDENTITY(1,1) NOT NULL,
	[parent_id] [int] NULL,
	[category_name] [nvarchar](100) NOT NULL,
PRIMARY KEY CLUSTERED 
(
	[category_id] ASC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, IGNORE_DUP_KEY = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY]
) ON [PRIMARY]
GO
/****** Object:  Table [dbo].[ConsultationRequests]    Script Date: 12/17/2026 9:25:34 PM ******/
SET ANSI_NULLS ON
GO
SET QUOTED_IDENTIFIER ON
GO
CREATE TABLE [dbo].[ConsultationRequests](
	[request_id] [int] IDENTITY(1,1) NOT NULL,
	[customer_id] [int] NOT NULL,
	[staff_id] [int] NULL,
	[purpose] [nvarchar](100) NOT NULL,
	[budget] [decimal](18, 2) NOT NULL,
	[note] [nvarchar](1000) NOT NULL,
	[status] [varchar](20) NOT NULL,
	[recommendation] [nvarchar](2000) NULL,
	[created_date] [datetime] NOT NULL,
	[updated_date] [datetime] NULL,
PRIMARY KEY CLUSTERED 
(
	[request_id] ASC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, IGNORE_DUP_KEY = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY]
) ON [PRIMARY]
GO
/****** Object:  Table [dbo].[OrderDetails]    Script Date: 12/17/2026 9:25:34 PM ******/
SET ANSI_NULLS ON
GO
SET QUOTED_IDENTIFIER ON
GO
CREATE TABLE [dbo].[OrderDetails](
	[order_detail_id] [int] IDENTITY(1,1) NOT NULL,
	[order_id] [int] NOT NULL,
	[product_id] [int] NOT NULL,
	[quantity] [int] NOT NULL,
	[unit_price] [decimal](12, 0) NOT NULL,
PRIMARY KEY CLUSTERED 
(
	[order_detail_id] ASC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, IGNORE_DUP_KEY = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY]
) ON [PRIMARY]
GO
/****** Object:  Table [dbo].[Orders]    Script Date: 12/17/2026 9:25:34 PM ******/
SET ANSI_NULLS ON
GO
SET QUOTED_IDENTIFIER ON
GO
CREATE TABLE [dbo].[Orders](
	[order_id] [int] IDENTITY(1,1) NOT NULL,
	[customer_id] [int] NOT NULL,
	[staff_id] [int] NULL,
	[promo_id] [int] NULL,
	[order_channel] [varchar](10) NOT NULL,
	[status] [varchar](20) NOT NULL,
	[shipping_address] [nvarchar](255) NOT NULL,
	[created_date] [datetime] NOT NULL,
	[payment_method] [varchar](20) NOT NULL,
	[payment_status] [varchar](20) NOT NULL,
PRIMARY KEY CLUSTERED 
(
	[order_id] ASC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, IGNORE_DUP_KEY = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY]
) ON [PRIMARY]
GO
/****** Object:  Table [dbo].[Products]    Script Date: 12/17/2026 9:25:34 PM ******/
SET ANSI_NULLS ON
GO
SET QUOTED_IDENTIFIER ON
GO
CREATE TABLE [dbo].[Products](
	[product_id] [int] IDENTITY(1,1) NOT NULL,
	[category_id] [int] NOT NULL,
	[product_name] [nvarchar](200) NOT NULL,
	[specs] [nvarchar](500) NULL,
	[price] [decimal](12, 0) NOT NULL,
	[stock_quantity] [int] NOT NULL,
	[is_available] [bit] NOT NULL,
	[image_url] [nvarchar](500) NULL,
PRIMARY KEY CLUSTERED 
(
	[product_id] ASC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, IGNORE_DUP_KEY = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY]
) ON [PRIMARY]
GO
/****** Object:  Table [dbo].[Promotions]    Script Date: 12/17/2026 9:25:34 PM ******/
SET ANSI_NULLS ON
GO
SET QUOTED_IDENTIFIER ON
GO
CREATE TABLE [dbo].[Promotions](
	[promo_id] [int] IDENTITY(1,1) NOT NULL,
	[code] [varchar](30) NOT NULL,
	[discount_type] [varchar](10) NOT NULL,
	[discount_value] [decimal](12, 0) NOT NULL,
	[start_date] [date] NOT NULL,
	[end_date] [date] NOT NULL,
PRIMARY KEY CLUSTERED 
(
	[promo_id] ASC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, IGNORE_DUP_KEY = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY]
) ON [PRIMARY]
GO
/****** Object:  Table [dbo].[Reviews]    Script Date: 12/17/2026 9:25:34 PM ******/
SET ANSI_NULLS ON
GO
SET QUOTED_IDENTIFIER ON
GO
CREATE TABLE [dbo].[Reviews](
	[review_id] [int] IDENTITY(1,1) NOT NULL,
	[user_id] [int] NOT NULL,
	[product_id] [int] NOT NULL,
	[rating] [int] NOT NULL,
	[comment] [nvarchar](500) NULL,
	[created_date] [datetime] NOT NULL,
PRIMARY KEY CLUSTERED 
(
	[review_id] ASC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, IGNORE_DUP_KEY = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY]
) ON [PRIMARY]
GO
/****** Object:  Table [dbo].[Roles]    Script Date: 12/17/2026 9:25:34 PM ******/
SET ANSI_NULLS ON
GO
SET QUOTED_IDENTIFIER ON
GO
CREATE TABLE [dbo].[Roles](
	[role_id] [int] IDENTITY(1,1) NOT NULL,
	[role_name] [varchar](30) NOT NULL,
PRIMARY KEY CLUSTERED 
(
	[role_id] ASC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, IGNORE_DUP_KEY = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY]
) ON [PRIMARY]
GO
/****** Object:  Table [dbo].[StockAudits]    Script Date: 12/17/2026 9:25:34 PM ******/
SET ANSI_NULLS ON
GO
SET QUOTED_IDENTIFIER ON
GO
CREATE TABLE [dbo].[StockAudits](
	[audit_id] [int] IDENTITY(1,1) NOT NULL,
	[product_id] [int] NOT NULL,
	[staff_id] [int] NOT NULL,
	[system_quantity] [int] NOT NULL,
	[actual_quantity] [int] NOT NULL,
	[difference] [int] NOT NULL,
	[note] [nvarchar](500) NULL,
	[created_date] [datetime] NOT NULL,
PRIMARY KEY CLUSTERED 
(
	[audit_id] ASC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, IGNORE_DUP_KEY = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY]
) ON [PRIMARY]
GO
/****** Object:  Table [dbo].[StockReceiptDetails]    Script Date: 12/17/2026 9:25:34 PM ******/
SET ANSI_NULLS ON
GO
SET QUOTED_IDENTIFIER ON
GO
CREATE TABLE [dbo].[StockReceiptDetails](
	[receipt_detail_id] [int] IDENTITY(1,1) NOT NULL,
	[receipt_id] [int] NOT NULL,
	[product_id] [int] NOT NULL,
	[quantity] [int] NOT NULL,
	[import_price] [decimal](12, 0) NOT NULL,
PRIMARY KEY CLUSTERED 
(
	[receipt_detail_id] ASC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, IGNORE_DUP_KEY = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY]
) ON [PRIMARY]
GO
/****** Object:  Table [dbo].[StockReceipts]    Script Date: 12/17/2026 9:25:34 PM ******/
SET ANSI_NULLS ON
GO
SET QUOTED_IDENTIFIER ON
GO
CREATE TABLE [dbo].[StockReceipts](
	[receipt_id] [int] IDENTITY(1,1) NOT NULL,
	[supplier_id] [int] NOT NULL,
	[warehouse_staff_id] [int] NOT NULL,
	[receipt_date] [date] NOT NULL,
	[status] [varchar](20) NOT NULL,
PRIMARY KEY CLUSTERED 
(
	[receipt_id] ASC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, IGNORE_DUP_KEY = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY]
) ON [PRIMARY]
GO
/****** Object:  Table [dbo].[Suppliers]    Script Date: 12/17/2026 9:25:34 PM ******/
SET ANSI_NULLS ON
GO
SET QUOTED_IDENTIFIER ON
GO
CREATE TABLE [dbo].[Suppliers](
	[supplier_id] [int] IDENTITY(1,1) NOT NULL,
	[supplier_name] [nvarchar](150) NOT NULL,
	[contact_info] [nvarchar](255) NULL,
	[debt_amount] [decimal](14, 0) NOT NULL,
PRIMARY KEY CLUSTERED 
(
	[supplier_id] ASC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, IGNORE_DUP_KEY = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY]
) ON [PRIMARY]
GO
/****** Object:  Table [dbo].[Users]    Script Date: 12/17/2026 9:25:34 PM ******/
SET ANSI_NULLS ON
GO
SET QUOTED_IDENTIFIER ON
GO
CREATE TABLE [dbo].[Users](
	[user_id] [int] IDENTITY(1,1) NOT NULL,
	[role_id] [int] NOT NULL,
	[username] [varchar](50) NOT NULL,
	[password] [varchar](100) NOT NULL,
	[fullname] [nvarchar](100) NOT NULL,
	[email] [varchar](100) NULL,
	[phone] [varchar](15) NULL,
	[is_active] [bit] NOT NULL,
PRIMARY KEY CLUSTERED 
(
	[user_id] ASC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, IGNORE_DUP_KEY = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY]
) ON [PRIMARY]
GO
/****** Object:  Table [dbo].[WarrantyRequests]    Script Date: 12/17/2026 9:25:34 PM ******/
SET ANSI_NULLS ON
GO
SET QUOTED_IDENTIFIER ON
GO
CREATE TABLE [dbo].[WarrantyRequests](
	[request_id] [int] IDENTITY(1,1) NOT NULL,
	[order_detail_id] [int] NOT NULL,
	[user_id] [int] NOT NULL,
	[tech_staff_id] [int] NULL,
	[request_type] [varchar](20) NOT NULL,
	[issue_description] [nvarchar](500) NOT NULL,
	[status] [varchar](20) NOT NULL,
	[created_date] [datetime] NOT NULL,
	[resolution_note] [nvarchar](500) NULL,
PRIMARY KEY CLUSTERED 
(
	[request_id] ASC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, IGNORE_DUP_KEY = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY]
) ON [PRIMARY]
GO
SET IDENTITY_INSERT [dbo].[Categories] ON 

INSERT [dbo].[Categories] ([category_id], [parent_id], [category_name]) VALUES (1, NULL, N'Điện thoại')
INSERT [dbo].[Categories] ([category_id], [parent_id], [category_name]) VALUES (2, NULL, N'Laptop')
INSERT [dbo].[Categories] ([category_id], [parent_id], [category_name]) VALUES (3, NULL, N'Linh kiện máy tính')
INSERT [dbo].[Categories] ([category_id], [parent_id], [category_name]) VALUES (4, NULL, N'Chuột')
INSERT [dbo].[Categories] ([category_id], [parent_id], [category_name]) VALUES (5, NULL, N'Bàn phím')
INSERT [dbo].[Categories] ([category_id], [parent_id], [category_name]) VALUES (6, NULL, N'Camera')
INSERT [dbo].[Categories] ([category_id], [parent_id], [category_name]) VALUES (7, NULL, N'Đồng hồ')
INSERT [dbo].[Categories] ([category_id], [parent_id], [category_name]) VALUES (8, 2, N'Laptop văn phòng')
INSERT [dbo].[Categories] ([category_id], [parent_id], [category_name]) VALUES (9, 2, N'Laptop gaming')
INSERT [dbo].[Categories] ([category_id], [parent_id], [category_name]) VALUES (10, 3, N'CPU')
INSERT [dbo].[Categories] ([category_id], [parent_id], [category_name]) VALUES (11, 3, N'RAM')
INSERT [dbo].[Categories] ([category_id], [parent_id], [category_name]) VALUES (12, 3, N'Ổ cứng SSD')
SET IDENTITY_INSERT [dbo].[Categories] OFF
GO
SET IDENTITY_INSERT [dbo].[OrderDetails] ON 

INSERT [dbo].[OrderDetails] ([order_detail_id], [order_id], [product_id], [quantity], [unit_price]) VALUES (1, 1, 1, 1, CAST(22000000 AS Decimal(12, 0)))
INSERT [dbo].[OrderDetails] ([order_detail_id], [order_id], [product_id], [quantity], [unit_price]) VALUES (2, 1, 9, 2, CAST(400000 AS Decimal(12, 0)))
INSERT [dbo].[OrderDetails] ([order_detail_id], [order_id], [product_id], [quantity], [unit_price]) VALUES (3, 2, 4, 1, CAST(25890000 AS Decimal(12, 0)))
INSERT [dbo].[OrderDetails] ([order_detail_id], [order_id], [product_id], [quantity], [unit_price]) VALUES (4, 2, 8, 1, CAST(1200000 AS Decimal(12, 0)))
INSERT [dbo].[OrderDetails] ([order_detail_id], [order_id], [product_id], [quantity], [unit_price]) VALUES (5, 3, 10, 1, CAST(1500000 AS Decimal(12, 0)))
INSERT [dbo].[OrderDetails] ([order_detail_id], [order_id], [product_id], [quantity], [unit_price]) VALUES (6, 3, 9, 1, CAST(400000 AS Decimal(12, 0)))
INSERT [dbo].[OrderDetails] ([order_detail_id], [order_id], [product_id], [quantity], [unit_price]) VALUES (7, 4, 3, 1, CAST(17500000 AS Decimal(12, 0)))
INSERT [dbo].[OrderDetails] ([order_detail_id], [order_id], [product_id], [quantity], [unit_price]) VALUES (8, 4, 7, 2, CAST(950000 AS Decimal(12, 0)))
INSERT [dbo].[OrderDetails] ([order_detail_id], [order_id], [product_id], [quantity], [unit_price]) VALUES (9, 5, 6, 1, CAST(3500000 AS Decimal(12, 0)))
INSERT [dbo].[OrderDetails] ([order_detail_id], [order_id], [product_id], [quantity], [unit_price]) VALUES (10, 6, 5, 2, CAST(34900000 AS Decimal(12, 0)))
INSERT [dbo].[OrderDetails] ([order_detail_id], [order_id], [product_id], [quantity], [unit_price]) VALUES (22, 14, 9, 1, CAST(400000 AS Decimal(12, 0)))
INSERT [dbo].[OrderDetails] ([order_detail_id], [order_id], [product_id], [quantity], [unit_price]) VALUES (23, 15, 9, 2, CAST(400000 AS Decimal(12, 0)))
INSERT [dbo].[OrderDetails] ([order_detail_id], [order_id], [product_id], [quantity], [unit_price]) VALUES (46, 30, 4, 1, CAST(25890000 AS Decimal(12, 0)))
INSERT [dbo].[OrderDetails] ([order_detail_id], [order_id], [product_id], [quantity], [unit_price]) VALUES (92, 64, 23, 1, CAST(4590000 AS Decimal(12, 0)))
INSERT [dbo].[OrderDetails] ([order_detail_id], [order_id], [product_id], [quantity], [unit_price]) VALUES (130, 94, 25, 1, CAST(10990000 AS Decimal(12, 0)))
INSERT [dbo].[OrderDetails] ([order_detail_id], [order_id], [product_id], [quantity], [unit_price]) VALUES (146, 108, 24, 1, CAST(890000 AS Decimal(12, 0)))
INSERT [dbo].[OrderDetails] ([order_detail_id], [order_id], [product_id], [quantity], [unit_price]) VALUES (147, 109, 21, 1, CAST(2650000 AS Decimal(12, 0)))
SET IDENTITY_INSERT [dbo].[OrderDetails] OFF
GO
SET IDENTITY_INSERT [dbo].[Orders] ON 

INSERT [dbo].[Orders] ([order_id], [customer_id], [staff_id], [promo_id], [order_channel], [status], [shipping_address], [created_date], [payment_method], [payment_status]) VALUES (1, 5, 2, NULL, N'ONLINE', N'COMPLETED', N'12 Nguyễn Huệ, Quận 1, TP.HCM', CAST(N'2026-10-05T00:00:00.000' AS DateTime), N'COD', N'PAID')
INSERT [dbo].[Orders] ([order_id], [customer_id], [staff_id], [promo_id], [order_channel], [status], [shipping_address], [created_date], [payment_method], [payment_status]) VALUES (2, 5, 2, 1, N'ONLINE', N'COMPLETED', N'12 Nguyễn Huệ, Quận 1, TP.HCM', CAST(N'2026-11-02T00:00:00.000' AS DateTime), N'COD', N'PAID')
INSERT [dbo].[Orders] ([order_id], [customer_id], [staff_id], [promo_id], [order_channel], [status], [shipping_address], [created_date], [payment_method], [payment_status]) VALUES (3, 6, 2, NULL, N'POS', N'COMPLETED', N'Mua trực tiếp tại quầy', CAST(N'2026-11-08T00:00:00.000' AS DateTime), N'COD', N'PAID')
INSERT [dbo].[Orders] ([order_id], [customer_id], [staff_id], [promo_id], [order_channel], [status], [shipping_address], [created_date], [payment_method], [payment_status]) VALUES (4, 6, 2, 2, N'ONLINE', N'SHIPPING', N'45 Lê Lợi, Quận 3, TP.HCM', CAST(N'2026-11-25T00:00:00.000' AS DateTime), N'COD', N'UNPAID')
INSERT [dbo].[Orders] ([order_id], [customer_id], [staff_id], [promo_id], [order_channel], [status], [shipping_address], [created_date], [payment_method], [payment_status]) VALUES (5, 5, NULL, NULL, N'ONLINE', N'PENDING', N'12 Nguyễn Huệ, Quận 1, TP.HCM', CAST(N'2026-11-27T00:00:00.000' AS DateTime), N'COD', N'UNPAID')
INSERT [dbo].[Orders] ([order_id], [customer_id], [staff_id], [promo_id], [order_channel], [status], [shipping_address], [created_date], [payment_method], [payment_status]) VALUES (6, 6, NULL, NULL, N'ONLINE', N'PENDING_APPROVAL', N'45 Lê Lợi, Quận 3, TP.HCM', CAST(N'2026-11-27T00:00:00.000' AS DateTime), N'COD', N'UNPAID')
INSERT [dbo].[Orders] ([order_id], [customer_id], [staff_id], [promo_id], [order_channel], [status], [shipping_address], [created_date], [payment_method], [payment_status]) VALUES (14, 5, NULL, NULL, N'ONLINE', N'CANCELLED', N'cdscs', CAST(N'2026-12-04T15:50:44.000' AS DateTime), N'COD', N'UNPAID')
INSERT [dbo].[Orders] ([order_id], [customer_id], [staff_id], [promo_id], [order_channel], [status], [shipping_address], [created_date], [payment_method], [payment_status]) VALUES (15, 5, NULL, NULL, N'ONLINE', N'CANCELLED', N'ádcaaaa', CAST(N'2026-12-04T15:51:30.000' AS DateTime), N'COD', N'UNPAID')
INSERT [dbo].[Orders] ([order_id], [customer_id], [staff_id], [promo_id], [order_channel], [status], [shipping_address], [created_date], [payment_method], [payment_status]) VALUES (30, 1, NULL, NULL, N'ONLINE', N'CANCELLED', N'hfsudhfsdi', CAST(N'2026-12-05T20:46:20.000' AS DateTime), N'COD', N'UNPAID')
INSERT [dbo].[Orders] ([order_id], [customer_id], [staff_id], [promo_id], [order_channel], [status], [shipping_address], [created_date], [payment_method], [payment_status]) VALUES (64, 5, 1, NULL, N'ONLINE', N'CONFIRMED', N'horus bình dương', CAST(N'2026-12-10T12:58:23.000' AS DateTime), N'COD', N'UNPAID')
INSERT [dbo].[Orders] ([order_id], [customer_id], [staff_id], [promo_id], [order_channel], [status], [shipping_address], [created_date], [payment_method], [payment_status]) VALUES (94, 5, 2, 2, N'ONLINE', N'COMPLETED', N'chung cư thái an', CAST(N'2026-12-12T13:30:08.000' AS DateTime), N'COD', N'PAID')
INSERT [dbo].[Orders] ([order_id], [customer_id], [staff_id], [promo_id], [order_channel], [status], [shipping_address], [created_date], [payment_method], [payment_status]) VALUES (108, 5, 2, NULL, N'ONLINE', N'SHIPPING', N'12 nguyễn huệ', CAST(N'2026-12-12T18:37:56.000' AS DateTime), N'BANK_TRANSFER', N'PAID')
INSERT [dbo].[Orders] ([order_id], [customer_id], [staff_id], [promo_id], [order_channel], [status], [shipping_address], [created_date], [payment_method], [payment_status]) VALUES (109, 5, 1, NULL, N'ONLINE', N'COMPLETED', N'binh dương', CAST(N'2026-12-12T18:52:04.000' AS DateTime), N'BANK_TRANSFER', N'PAID')
SET IDENTITY_INSERT [dbo].[Orders] OFF
GO
SET IDENTITY_INSERT [dbo].[Products] ON 

INSERT [dbo].[Products] ([product_id], [category_id], [product_name], [specs], [price], [stock_quantity], [is_available], [image_url]) VALUES (1, 1, N'iPhone 15 128GB', N'Chip A16 | RAM 6GB | 128GB | 6.1 inch', CAST(22000000 AS Decimal(12, 0)), 20, 1, N'https://images.pexels.com/photos/34018284/pexels-photo-34018284.jpeg')
INSERT [dbo].[Products] ([product_id], [category_id], [product_name], [specs], [price], [stock_quantity], [is_available], [image_url]) VALUES (2, 1, N'Samsung Galaxy S24', N'Snapdragon 8 Gen 3 | RAM 8GB | 256GB', CAST(19000000 AS Decimal(12, 0)), 15, 1, N'https://images.pexels.com/photos/30466740/pexels-photo-30466740.jpeg')
INSERT [dbo].[Products] ([product_id], [category_id], [product_name], [specs], [price], [stock_quantity], [is_available], [image_url]) VALUES (3, 8, N'Dell Inspiron 15', N'Core i5-1235U | RAM 16GB | SSD 512GB', CAST(17500000 AS Decimal(12, 0)), 8, 1, N'https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcS7reaHBzzUXobqXeP6oEhFYMV3V3DFrK34UAyOXEw6nA&s=10')
INSERT [dbo].[Products] ([product_id], [category_id], [product_name], [specs], [price], [stock_quantity], [is_available], [image_url]) VALUES (4, 9, N'Lenovo LOQ 15IRH8', N'Core i5 | RAM 16GB | SSD 512GB | RTX 3050', CAST(25890000 AS Decimal(12, 0)), 5, 1, N'https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcTfL37jEOg_hU30GiI6efm4JgCovNfCpM7O8NiE_2hk1Q&s=10')
INSERT [dbo].[Products] ([product_id], [category_id], [product_name], [specs], [price], [stock_quantity], [is_available], [image_url]) VALUES (5, 9, N'MSI Katana 15', N'Core i7 | RAM 16GB | SSD 1TB | RTX 4060', CAST(34900000 AS Decimal(12, 0)), 0, 1, N'https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcQ8fjeUBhu4gB2vUDhBslMWN_ehXnhtd_H7pvwKYCAlnQ&s=10')
INSERT [dbo].[Products] ([product_id], [category_id], [product_name], [specs], [price], [stock_quantity], [is_available], [image_url]) VALUES (6, 10, N'CPU Intel Core i5-12400F', N'Socket LGA1700 | 6 nhân 12 luồng', CAST(3500000 AS Decimal(12, 0)), 30, 1, N'https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcSVVdT-8SHYnIvixkZ6wvzAoemcN2da4ER3sZXFla-EcA&s=10')
INSERT [dbo].[Products] ([product_id], [category_id], [product_name], [specs], [price], [stock_quantity], [is_available], [image_url]) VALUES (7, 11, N'RAM Kingston Fury 16GB DDR4', N'DDR4 | 16GB | Bus 3200MHz', CAST(950000 AS Decimal(12, 0)), 40, 1, N'https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcR22eLeX_Jit-dXG2wNN1BTX7Jg9xwL-eRz9wg9JSkS3g&s=10')
INSERT [dbo].[Products] ([product_id], [category_id], [product_name], [specs], [price], [stock_quantity], [is_available], [image_url]) VALUES (8, 12, N'SSD Samsung 980 500GB', N'NVMe M.2 | 500GB | PCIe 3.0', CAST(1200000 AS Decimal(12, 0)), 25, 1, N'https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcSR3kndjGMgzXX7tOnQj-1xUvaZvYma_PIPZceEjG4daQ&s=10')
INSERT [dbo].[Products] ([product_id], [category_id], [product_name], [specs], [price], [stock_quantity], [is_available], [image_url]) VALUES (9, 4, N'Chuột Logitech G102', N'Optical | 8000 DPI | USB', CAST(400000 AS Decimal(12, 0)), 50, 1, N'https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcSzQo3L-KH7U_2lTiQSEZysTubdxTY1QXOOK5BlgpBTqA&s=10')
INSERT [dbo].[Products] ([product_id], [category_id], [product_name], [specs], [price], [stock_quantity], [is_available], [image_url]) VALUES (10, 5, N'Bàn phím cơ Akko 3068', N'Hot-swap | 68 phím | Bluetooth', CAST(1500000 AS Decimal(12, 0)), 25, 1, N'https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcRyv2hVEt7nd_7TC9Zwo8gNaSHxS9ImAAzLOoDBEEW0WQ&s')
INSERT [dbo].[Products] ([product_id], [category_id], [product_name], [specs], [price], [stock_quantity], [is_available], [image_url]) VALUES (11, 6, N'Camera Imou Ranger 2MP', N'1080P | Wifi | Xoay 360', CAST(650000 AS Decimal(12, 0)), 18, 1, N'https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcR3IpGrAxWWxZUUSE34EjRyofACpnGjWx2MTB7SjXy6dA&s')
INSERT [dbo].[Products] ([product_id], [category_id], [product_name], [specs], [price], [stock_quantity], [is_available], [image_url]) VALUES (12, 7, N'Đồng hồ thông minh Xiaomi Band 8', N'AMOLED 1.62 inch | Pin 16 ngày', CAST(1200000 AS Decimal(12, 0)), 5, 0, N'https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcTLzq-QWXudyGimzlf5zpiDBvYpfBKNXP9Dl9ADmK-h0A&s=10')
INSERT [dbo].[Products] ([product_id], [category_id], [product_name], [specs], [price], [stock_quantity], [is_available], [image_url]) VALUES (13, 1, N'iPhone 16 Pro Max 256GB', N'Chip A18 Pro | RAM 8GB | 256GB | 6.9 inch Titan', CAST(34990000 AS Decimal(12, 0)), 12, 1, N'https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcQslj4x9cpFgW-Kq19g5v5rWKQUS7bt26aQcwzy_K4clQ&s=10')
INSERT [dbo].[Products] ([product_id], [category_id], [product_name], [specs], [price], [stock_quantity], [is_available], [image_url]) VALUES (14, 1, N'Xiaomi 14 Ultra 512GB', N'Snapdragon 8 Gen 3 | RAM 16GB | 512GB | Camera Leica', CAST(29990000 AS Decimal(12, 0)), 4, 1, N'https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcS2PuEIQFt0ROhlpJ8jzw-EaDftvZwg-zdpfZDuPfZatQ&s=10')
INSERT [dbo].[Products] ([product_id], [category_id], [product_name], [specs], [price], [stock_quantity], [is_available], [image_url]) VALUES (15, 8, N'MacBook Pro 16 M3 Max', N'Apple M3 Max | RAM 36GB | SSD 1TB | 16.2 inch Liquid Retina', CAST(89990000 AS Decimal(12, 0)), 2, 1, N'https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcQpnCy5VM4YCKndNeM6AjF8yXRIdH8c10XskYX86_apWA&s=10')
INSERT [dbo].[Products] ([product_id], [category_id], [product_name], [specs], [price], [stock_quantity], [is_available], [image_url]) VALUES (16, 8, N'ASUS Zenbook 14 OLED', N'Core Ultra 7 155H | RAM 16GB | SSD 1TB | 2.8K OLED', CAST(27490000 AS Decimal(12, 0)), 14, 1, N'https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcRcUtn-4b14Q3bPEUWS8Iq82iY8MjBMeDS6qMH4DNgSoA&s=10')
INSERT [dbo].[Products] ([product_id], [category_id], [product_name], [specs], [price], [stock_quantity], [is_available], [image_url]) VALUES (17, 9, N'ASUS ROG Strix SCAR 16', N'Core i9-14900HX | RAM 32GB | SSD 2TB | RTX 4080 12GB', CAST(72990000 AS Decimal(12, 0)), 2, 1, N'https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcTln-GAw-jPiJBkdLm-3lC0q0whChkaAbHo6KZL7V8zyA&s=10')
INSERT [dbo].[Products] ([product_id], [category_id], [product_name], [specs], [price], [stock_quantity], [is_available], [image_url]) VALUES (18, 9, N'Acer Predator Helios Neo 16', N'Core i7-13700HX | RAM 16GB | SSD 1TB | RTX 4060 8GB', CAST(38990000 AS Decimal(12, 0)), 9, 1, N'https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcTqOd9H0sipD9qvyCMKJ2AX_f4_w90mly_bPcBMcI4g-Q&s')
INSERT [dbo].[Products] ([product_id], [category_id], [product_name], [specs], [price], [stock_quantity], [is_available], [image_url]) VALUES (19, 10, N'CPU AMD Ryzen 7 7800X3D', N'Socket AM5 | 8 nhân 16 luồng | 3D V-Cache 96MB', CAST(10490000 AS Decimal(12, 0)), 16, 1, N'https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcTwKWUKEE1IBY-GWYT12uQCJ45NeRtMSAk3ACofrUym4A&s=10')
INSERT [dbo].[Products] ([product_id], [category_id], [product_name], [specs], [price], [stock_quantity], [is_available], [image_url]) VALUES (20, 11, N'RAM Corsair Vengeance 32GB DDR5', N'DDR5 | 32GB (2x16GB) | Bus 6000MHz | RGB', CAST(3190000 AS Decimal(12, 0)), 22, 1, N'https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcRdjbKECVrX_StriCoCVLrYl7R5GVf-rR5eqQ-fVJ8jgg&s=10')
INSERT [dbo].[Products] ([product_id], [category_id], [product_name], [specs], [price], [stock_quantity], [is_available], [image_url]) VALUES (21, 12, N'SSD WD Black SN850X 1TB', N'NVMe M.2 | 1TB | PCIe Gen4 | 7300MB/s', CAST(2650000 AS Decimal(12, 0)), 18, 1, N'https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcRfjVhqUc_lT81QA0J5-xp0w64QRYTZBhh5Ga1VMftdtw&s=10')
INSERT [dbo].[Products] ([product_id], [category_id], [product_name], [specs], [price], [stock_quantity], [is_available], [image_url]) VALUES (22, 4, N'Chuột Logitech G Pro X Superlight 2', N'HERO 2 32000 DPI | Không dây Lightspeed | 60g', CAST(3490000 AS Decimal(12, 0)), 5, 1, N'https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcQ-XSvgojmcnNJwomm5L_5Ns1dNkohltSPmAimhIbr0kA&s=10')
INSERT [dbo].[Products] ([product_id], [category_id], [product_name], [specs], [price], [stock_quantity], [is_available], [image_url]) VALUES (23, 5, N'Bàn phím cơ Keychron Q1 Pro', N'Khung nhôm CNC | Bluetooth 5.1 | Hot-swap | QMK/VIA', CAST(4590000 AS Decimal(12, 0)), 10, 1, N'https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcQ_f9Uc6Dem8xncpjqCWaR7RmGmpMQyWG3zn-6x8C01mQ&s')
INSERT [dbo].[Products] ([product_id], [category_id], [product_name], [specs], [price], [stock_quantity], [is_available], [image_url]) VALUES (24, 6, N'Camera Ezviz C6N 4MP 2K', N'2K+ 4MP | Xoay 360 | Đàm thoại 2 chiều | Hồng ngoại', CAST(890000 AS Decimal(12, 0)), 23, 1, N'https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcTxTuvUPkFx9n_4dG56xuIRID9OndlFrjOjRI0eFFz67g&s=10')
INSERT [dbo].[Products] ([product_id], [category_id], [product_name], [specs], [price], [stock_quantity], [is_available], [image_url]) VALUES (25, 7, N'Apple Watch Series 9 GPS 45mm', N'Chip S9 | Màn hình Retina Always-On | Đo SpO2 & ECG', CAST(10990000 AS Decimal(12, 0)), 3, 1, N'https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcQJDdIPSIY3iLRnWnL8sISUCJs959FgPfXQ50AYfbi5zA&s=10')
SET IDENTITY_INSERT [dbo].[Products] OFF
GO
SET IDENTITY_INSERT [dbo].[Promotions] ON 

INSERT [dbo].[Promotions] ([promo_id], [code], [discount_type], [discount_value], [start_date], [end_date]) VALUES (1, N'WELCOME10', N'PERCENT', CAST(10 AS Decimal(12, 0)), CAST(N'2026-01-01' AS Date), CAST(N'2026-12-31' AS Date))
INSERT [dbo].[Promotions] ([promo_id], [code], [discount_type], [discount_value], [start_date], [end_date]) VALUES (2, N'GIAM500K', N'AMOUNT', CAST(500000 AS Decimal(12, 0)), CAST(N'2026-11-01' AS Date), CAST(N'2026-12-31' AS Date))
INSERT [dbo].[Promotions] ([promo_id], [code], [discount_type], [discount_value], [start_date], [end_date]) VALUES (3, N'TET2026', N'PERCENT', CAST(15 AS Decimal(12, 0)), CAST(N'2026-01-15' AS Date), CAST(N'2026-02-15' AS Date))
SET IDENTITY_INSERT [dbo].[Promotions] OFF
GO
SET IDENTITY_INSERT [dbo].[Reviews] ON 

INSERT [dbo].[Reviews] ([review_id], [user_id], [product_id], [rating], [comment], [created_date]) VALUES (1, 5, 1, 5, N'Máy chạy mượt, giao hàng nhanh', CAST(N'2026-10-10T00:00:00.000' AS DateTime))
INSERT [dbo].[Reviews] ([review_id], [user_id], [product_id], [rating], [comment], [created_date]) VALUES (2, 5, 4, 4, N'Hiệu năng tốt, hơi nóng khi chơi lâu', CAST(N'2026-11-15T00:00:00.000' AS DateTime))
INSERT [dbo].[Reviews] ([review_id], [user_id], [product_id], [rating], [comment], [created_date]) VALUES (3, 6, 10, 5, N'Gõ êm, kết nối ổn định', CAST(N'2026-11-12T00:00:00.000' AS DateTime))
SET IDENTITY_INSERT [dbo].[Reviews] OFF
GO
SET IDENTITY_INSERT [dbo].[Roles] ON 

INSERT [dbo].[Roles] ([role_id], [role_name]) VALUES (1, N'ADMIN')
INSERT [dbo].[Roles] ([role_id], [role_name]) VALUES (5, N'CUSTOMER')
INSERT [dbo].[Roles] ([role_id], [role_name]) VALUES (2, N'SALES')
INSERT [dbo].[Roles] ([role_id], [role_name]) VALUES (4, N'TECHNICAL')
INSERT [dbo].[Roles] ([role_id], [role_name]) VALUES (3, N'WAREHOUSE')
SET IDENTITY_INSERT [dbo].[Roles] OFF
GO
SET IDENTITY_INSERT [dbo].[StockReceiptDetails] ON 

INSERT [dbo].[StockReceiptDetails] ([receipt_detail_id], [receipt_id], [product_id], [quantity], [import_price]) VALUES (1, 1, 6, 30, CAST(3000000 AS Decimal(12, 0)))
INSERT [dbo].[StockReceiptDetails] ([receipt_detail_id], [receipt_id], [product_id], [quantity], [import_price]) VALUES (2, 1, 7, 40, CAST(800000 AS Decimal(12, 0)))
INSERT [dbo].[StockReceiptDetails] ([receipt_detail_id], [receipt_id], [product_id], [quantity], [import_price]) VALUES (3, 2, 9, 50, CAST(300000 AS Decimal(12, 0)))
INSERT [dbo].[StockReceiptDetails] ([receipt_detail_id], [receipt_id], [product_id], [quantity], [import_price]) VALUES (4, 2, 10, 25, CAST(1200000 AS Decimal(12, 0)))
INSERT [dbo].[StockReceiptDetails] ([receipt_detail_id], [receipt_id], [product_id], [quantity], [import_price]) VALUES (5, 3, 1, 20, CAST(19500000 AS Decimal(12, 0)))
INSERT [dbo].[StockReceiptDetails] ([receipt_detail_id], [receipt_id], [product_id], [quantity], [import_price]) VALUES (6, 3, 2, 15, CAST(16500000 AS Decimal(12, 0)))
INSERT [dbo].[StockReceiptDetails] ([receipt_detail_id], [receipt_id], [product_id], [quantity], [import_price]) VALUES (25, 22, 12, 5, CAST(1200000 AS Decimal(12, 0)))
SET IDENTITY_INSERT [dbo].[StockReceiptDetails] OFF
GO
SET IDENTITY_INSERT [dbo].[StockReceipts] ON 

INSERT [dbo].[StockReceipts] ([receipt_id], [supplier_id], [warehouse_staff_id], [receipt_date], [status]) VALUES (1, 1, 3, CAST(N'2026-10-01' AS Date), N'RECEIVED')
INSERT [dbo].[StockReceipts] ([receipt_id], [supplier_id], [warehouse_staff_id], [receipt_date], [status]) VALUES (2, 2, 3, CAST(N'2026-10-15' AS Date), N'RECEIVED')
INSERT [dbo].[StockReceipts] ([receipt_id], [supplier_id], [warehouse_staff_id], [receipt_date], [status]) VALUES (3, 3, 3, CAST(N'2026-11-20' AS Date), N'PENDING')
INSERT [dbo].[StockReceipts] ([receipt_id], [supplier_id], [warehouse_staff_id], [receipt_date], [status]) VALUES (22, 1, 3, CAST(N'2026-12-13' AS Date), N'RECEIVED')
SET IDENTITY_INSERT [dbo].[StockReceipts] OFF
GO
SET IDENTITY_INSERT [dbo].[Suppliers] ON 

INSERT [dbo].[Suppliers] ([supplier_id], [supplier_name], [contact_info], [debt_amount]) VALUES (1, N'Công ty TNHH Phân phối ABC', N'0281234567 - abc@supplier.vn', CAST(15000000 AS Decimal(14, 0)))
INSERT [dbo].[Suppliers] ([supplier_id], [supplier_name], [contact_info], [debt_amount]) VALUES (2, N'Công ty CP Linh kiện Hòa Phát', N'0287654321 - hoaphat@supplier.vn', CAST(0 AS Decimal(14, 0)))
INSERT [dbo].[Suppliers] ([supplier_id], [supplier_name], [contact_info], [debt_amount]) VALUES (3, N'Nhà phân phối Điện thoại Minh Tâm', N'0289999888 - minhtam@supplier.vn', CAST(42000000 AS Decimal(14, 0)))
SET IDENTITY_INSERT [dbo].[Suppliers] OFF
GO
SET IDENTITY_INSERT [dbo].[Users] ON 

INSERT [dbo].[Users] ([user_id], [role_id], [username], [password], [fullname], [email], [phone], [is_active]) VALUES (1, 1, N'admin', N'$2a$12$6ivOQTep1hpQEkf8iqhvFOd1IFtRoKhaVIFFURSUKQR0V0MlPt/h.', N'Quản trị viên', N'admin@coretech.vn', N'0900000001', 1)
INSERT [dbo].[Users] ([user_id], [role_id], [username], [password], [fullname], [email], [phone], [is_active]) VALUES (2, 2, N'sales01', N'$2a$12$6ivOQTep1hpQEkf8iqhvFOd1IFtRoKhaVIFFURSUKQR0V0MlPt/h.', N'Nguyễn Minh Sales', N'sales01@coretech.vn', N'0900000002', 1)
INSERT [dbo].[Users] ([user_id], [role_id], [username], [password], [fullname], [email], [phone], [is_active]) VALUES (3, 3, N'kho01', N'$2a$12$6ivOQTep1hpQEkf8iqhvFOd1IFtRoKhaVIFFURSUKQR0V0MlPt/h.', N'Trần Văn Kho', N'kho01@coretech.vn', N'0900000003', 1)
INSERT [dbo].[Users] ([user_id], [role_id], [username], [password], [fullname], [email], [phone], [is_active]) VALUES (4, 4, N'kythuat01', N'$2a$12$6ivOQTep1hpQEkf8iqhvFOd1IFtRoKhaVIFFURSUKQR0V0MlPt/h.', N'Lê Kỹ Thuật', N'kythuat01@coretech.vn', N'0900000004', 1)
INSERT [dbo].[Users] ([user_id], [role_id], [username], [password], [fullname], [email], [phone], [is_active]) VALUES (5, 5, N'khach01', N'$2a$12$6ivOQTep1hpQEkf8iqhvFOd1IFtRoKhaVIFFURSUKQR0V0MlPt/h.', N'Nguyễn Văn An', N'an@gmail.com', N'0911000001', 1)
INSERT [dbo].[Users] ([user_id], [role_id], [username], [password], [fullname], [email], [phone], [is_active]) VALUES (6, 5, N'khach02', N'$2a$12$6ivOQTep1hpQEkf8iqhvFOd1IFtRoKhaVIFFURSUKQR0V0MlPt/h.', N'Trần Thị Bình', N'binh@gmail.com', N'0911000002', 1)
INSERT [dbo].[Users] ([user_id], [role_id], [username], [password], [fullname], [email], [phone], [is_active]) VALUES (7, 5, N'khach03', N'$2a$12$6ivOQTep1hpQEkf8iqhvFOd1IFtRoKhaVIFFURSUKQR0V0MlPt/h.', N'Lê Văn Cường', N'cuong@gmail.com', N'0911000003', 0)
SET IDENTITY_INSERT [dbo].[Users] OFF
GO
SET IDENTITY_INSERT [dbo].[WarrantyRequests] ON 

INSERT [dbo].[WarrantyRequests] ([request_id], [order_detail_id], [user_id], [tech_staff_id], [request_type], [issue_description], [status], [created_date], [resolution_note]) VALUES (1, 3, 5, 4, N'WARRANTY', N'Máy tự tắt nguồn khi chơi game', N'PROCESSING', CAST(N'2026-11-20T00:00:00.000' AS DateTime), NULL)
INSERT [dbo].[WarrantyRequests] ([request_id], [order_detail_id], [user_id], [tech_staff_id], [request_type], [issue_description], [status], [created_date], [resolution_note]) VALUES (2, 2, 5, NULL, N'RETURN_BASIC', N'Chuột bị double click', N'RECEIVED', CAST(N'2026-11-26T00:00:00.000' AS DateTime), NULL)
SET IDENTITY_INSERT [dbo].[WarrantyRequests] OFF
GO
SET ANSI_PADDING ON
GO
/****** Object:  Index [UQ__Promotio__357D4CF98866C5D2]    Script Date: 12/17/2026 9:25:34 PM ******/
ALTER TABLE [dbo].[Promotions] ADD UNIQUE NONCLUSTERED 
(
	[code] ASC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, SORT_IN_TEMPDB = OFF, IGNORE_DUP_KEY = OFF, ONLINE = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY]
GO
SET ANSI_PADDING ON
GO
/****** Object:  Index [UQ__Roles__783254B1DF2D8884]    Script Date: 12/17/2026 9:25:34 PM ******/
ALTER TABLE [dbo].[Roles] ADD UNIQUE NONCLUSTERED 
(
	[role_name] ASC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, SORT_IN_TEMPDB = OFF, IGNORE_DUP_KEY = OFF, ONLINE = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY]
GO
SET ANSI_PADDING ON
GO
/****** Object:  Index [UQ__Users__F3DBC5727D2A8B26]    Script Date: 12/17/2026 9:25:34 PM ******/
ALTER TABLE [dbo].[Users] ADD UNIQUE NONCLUSTERED 
(
	[username] ASC
)WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, SORT_IN_TEMPDB = OFF, IGNORE_DUP_KEY = OFF, ONLINE = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY]
GO
SET ANSI_PADDING ON
GO
/****** Object:  Index [UX_Users_Email]    Script Date: 12/17/2026 9:25:34 PM ******/
CREATE UNIQUE NONCLUSTERED INDEX [UX_Users_Email] ON [dbo].[Users]
(
	[email] ASC
)
WHERE ([email] IS NOT NULL)
WITH (PAD_INDEX = OFF, STATISTICS_NORECOMPUTE = OFF, SORT_IN_TEMPDB = OFF, IGNORE_DUP_KEY = OFF, DROP_EXISTING = OFF, ONLINE = OFF, ALLOW_ROW_LOCKS = ON, ALLOW_PAGE_LOCKS = ON, OPTIMIZE_FOR_SEQUENTIAL_KEY = OFF) ON [PRIMARY]
GO
ALTER TABLE [dbo].[ConsultationRequests] ADD  CONSTRAINT [DF_Consultation_Status]  DEFAULT ('PENDING') FOR [status]
GO
ALTER TABLE [dbo].[ConsultationRequests] ADD  CONSTRAINT [DF_Consultation_CreatedDate]  DEFAULT (getdate()) FOR [created_date]
GO
ALTER TABLE [dbo].[Orders] ADD  DEFAULT ('PENDING') FOR [status]
GO
ALTER TABLE [dbo].[Orders] ADD  DEFAULT (getdate()) FOR [created_date]
GO
ALTER TABLE [dbo].[Orders] ADD  CONSTRAINT [DF_Orders_PaymentMethod]  DEFAULT ('COD') FOR [payment_method]
GO
ALTER TABLE [dbo].[Orders] ADD  CONSTRAINT [DF_Orders_PaymentStatus]  DEFAULT ('UNPAID') FOR [payment_status]
GO
ALTER TABLE [dbo].[Products] ADD  DEFAULT ((0)) FOR [stock_quantity]
GO
ALTER TABLE [dbo].[Products] ADD  DEFAULT ((1)) FOR [is_available]
GO
ALTER TABLE [dbo].[Reviews] ADD  DEFAULT (getdate()) FOR [created_date]
GO
ALTER TABLE [dbo].[StockAudits] ADD  CONSTRAINT [DF_StockAudits_CreatedDate]  DEFAULT (getdate()) FOR [created_date]
GO
ALTER TABLE [dbo].[StockReceipts] ADD  DEFAULT (getdate()) FOR [receipt_date]
GO
ALTER TABLE [dbo].[StockReceipts] ADD  DEFAULT ('PENDING') FOR [status]
GO
ALTER TABLE [dbo].[Suppliers] ADD  DEFAULT ((0)) FOR [debt_amount]
GO
ALTER TABLE [dbo].[Users] ADD  DEFAULT ((1)) FOR [is_active]
GO
ALTER TABLE [dbo].[WarrantyRequests] ADD  CONSTRAINT [DF_Warranty_RequestType]  DEFAULT ('WARRANTY') FOR [request_type]
GO
ALTER TABLE [dbo].[WarrantyRequests] ADD  DEFAULT ('RECEIVED') FOR [status]
GO
ALTER TABLE [dbo].[WarrantyRequests] ADD  DEFAULT (getdate()) FOR [created_date]
GO
ALTER TABLE [dbo].[Categories]  WITH CHECK ADD  CONSTRAINT [FK_Categories_Parent] FOREIGN KEY([parent_id])
REFERENCES [dbo].[Categories] ([category_id])
GO
ALTER TABLE [dbo].[Categories] CHECK CONSTRAINT [FK_Categories_Parent]
GO
ALTER TABLE [dbo].[ConsultationRequests]  WITH CHECK ADD  CONSTRAINT [FK_Consultation_Customer] FOREIGN KEY([customer_id])
REFERENCES [dbo].[Users] ([user_id])
GO
ALTER TABLE [dbo].[ConsultationRequests] CHECK CONSTRAINT [FK_Consultation_Customer]
GO
ALTER TABLE [dbo].[ConsultationRequests]  WITH CHECK ADD  CONSTRAINT [FK_Consultation_Staff] FOREIGN KEY([staff_id])
REFERENCES [dbo].[Users] ([user_id])
GO
ALTER TABLE [dbo].[ConsultationRequests] CHECK CONSTRAINT [FK_Consultation_Staff]
GO
ALTER TABLE [dbo].[OrderDetails]  WITH CHECK ADD  CONSTRAINT [FK_OrderDetails_Orders] FOREIGN KEY([order_id])
REFERENCES [dbo].[Orders] ([order_id])
GO
ALTER TABLE [dbo].[OrderDetails] CHECK CONSTRAINT [FK_OrderDetails_Orders]
GO
ALTER TABLE [dbo].[OrderDetails]  WITH CHECK ADD  CONSTRAINT [FK_OrderDetails_Products] FOREIGN KEY([product_id])
REFERENCES [dbo].[Products] ([product_id])
GO
ALTER TABLE [dbo].[OrderDetails] CHECK CONSTRAINT [FK_OrderDetails_Products]
GO
ALTER TABLE [dbo].[Orders]  WITH CHECK ADD  CONSTRAINT [FK_Orders_Customer] FOREIGN KEY([customer_id])
REFERENCES [dbo].[Users] ([user_id])
GO
ALTER TABLE [dbo].[Orders] CHECK CONSTRAINT [FK_Orders_Customer]
GO
ALTER TABLE [dbo].[Orders]  WITH CHECK ADD  CONSTRAINT [FK_Orders_Promo] FOREIGN KEY([promo_id])
REFERENCES [dbo].[Promotions] ([promo_id])
GO
ALTER TABLE [dbo].[Orders] CHECK CONSTRAINT [FK_Orders_Promo]
GO
ALTER TABLE [dbo].[Orders]  WITH CHECK ADD  CONSTRAINT [FK_Orders_Staff] FOREIGN KEY([staff_id])
REFERENCES [dbo].[Users] ([user_id])
GO
ALTER TABLE [dbo].[Orders] CHECK CONSTRAINT [FK_Orders_Staff]
GO
ALTER TABLE [dbo].[Products]  WITH CHECK ADD  CONSTRAINT [FK_Products_Categories] FOREIGN KEY([category_id])
REFERENCES [dbo].[Categories] ([category_id])
GO
ALTER TABLE [dbo].[Products] CHECK CONSTRAINT [FK_Products_Categories]
GO
ALTER TABLE [dbo].[Reviews]  WITH CHECK ADD  CONSTRAINT [FK_Reviews_Products] FOREIGN KEY([product_id])
REFERENCES [dbo].[Products] ([product_id])
GO
ALTER TABLE [dbo].[Reviews] CHECK CONSTRAINT [FK_Reviews_Products]
GO
ALTER TABLE [dbo].[Reviews]  WITH CHECK ADD  CONSTRAINT [FK_Reviews_Users] FOREIGN KEY([user_id])
REFERENCES [dbo].[Users] ([user_id])
GO
ALTER TABLE [dbo].[Reviews] CHECK CONSTRAINT [FK_Reviews_Users]
GO
ALTER TABLE [dbo].[StockAudits]  WITH CHECK ADD  CONSTRAINT [FK_StockAudits_Products] FOREIGN KEY([product_id])
REFERENCES [dbo].[Products] ([product_id])
GO
ALTER TABLE [dbo].[StockAudits] CHECK CONSTRAINT [FK_StockAudits_Products]
GO
ALTER TABLE [dbo].[StockAudits]  WITH CHECK ADD  CONSTRAINT [FK_StockAudits_Staff] FOREIGN KEY([staff_id])
REFERENCES [dbo].[Users] ([user_id])
GO
ALTER TABLE [dbo].[StockAudits] CHECK CONSTRAINT [FK_StockAudits_Staff]
GO
ALTER TABLE [dbo].[StockReceiptDetails]  WITH CHECK ADD  CONSTRAINT [FK_ReceiptDetails_Products] FOREIGN KEY([product_id])
REFERENCES [dbo].[Products] ([product_id])
GO
ALTER TABLE [dbo].[StockReceiptDetails] CHECK CONSTRAINT [FK_ReceiptDetails_Products]
GO
ALTER TABLE [dbo].[StockReceiptDetails]  WITH CHECK ADD  CONSTRAINT [FK_ReceiptDetails_Receipts] FOREIGN KEY([receipt_id])
REFERENCES [dbo].[StockReceipts] ([receipt_id])
GO
ALTER TABLE [dbo].[StockReceiptDetails] CHECK CONSTRAINT [FK_ReceiptDetails_Receipts]
GO
ALTER TABLE [dbo].[StockReceipts]  WITH CHECK ADD  CONSTRAINT [FK_Receipts_Staff] FOREIGN KEY([warehouse_staff_id])
REFERENCES [dbo].[Users] ([user_id])
GO
ALTER TABLE [dbo].[StockReceipts] CHECK CONSTRAINT [FK_Receipts_Staff]
GO
ALTER TABLE [dbo].[StockReceipts]  WITH CHECK ADD  CONSTRAINT [FK_Receipts_Suppliers] FOREIGN KEY([supplier_id])
REFERENCES [dbo].[Suppliers] ([supplier_id])
GO
ALTER TABLE [dbo].[StockReceipts] CHECK CONSTRAINT [FK_Receipts_Suppliers]
GO
ALTER TABLE [dbo].[Users]  WITH CHECK ADD  CONSTRAINT [FK_Users_Roles] FOREIGN KEY([role_id])
REFERENCES [dbo].[Roles] ([role_id])
GO
ALTER TABLE [dbo].[Users] CHECK CONSTRAINT [FK_Users_Roles]
GO
ALTER TABLE [dbo].[WarrantyRequests]  WITH CHECK ADD  CONSTRAINT [FK_Warranty_OrderDetails] FOREIGN KEY([order_detail_id])
REFERENCES [dbo].[OrderDetails] ([order_detail_id])
GO
ALTER TABLE [dbo].[WarrantyRequests] CHECK CONSTRAINT [FK_Warranty_OrderDetails]
GO
ALTER TABLE [dbo].[WarrantyRequests]  WITH CHECK ADD  CONSTRAINT [FK_Warranty_Tech] FOREIGN KEY([tech_staff_id])
REFERENCES [dbo].[Users] ([user_id])
GO
ALTER TABLE [dbo].[WarrantyRequests] CHECK CONSTRAINT [FK_Warranty_Tech]
GO
ALTER TABLE [dbo].[WarrantyRequests]  WITH CHECK ADD  CONSTRAINT [FK_Warranty_User] FOREIGN KEY([user_id])
REFERENCES [dbo].[Users] ([user_id])
GO
ALTER TABLE [dbo].[WarrantyRequests] CHECK CONSTRAINT [FK_Warranty_User]
GO
ALTER TABLE [dbo].[ConsultationRequests]  WITH CHECK ADD  CONSTRAINT [CK_Consultation_Budget] CHECK  (([budget]>(0)))
GO
ALTER TABLE [dbo].[ConsultationRequests] CHECK CONSTRAINT [CK_Consultation_Budget]
GO
ALTER TABLE [dbo].[ConsultationRequests]  WITH CHECK ADD  CONSTRAINT [CK_Consultation_Status] CHECK  (([status]='CLOSED' OR [status]='ANSWERED' OR [status]='PENDING'))
GO
ALTER TABLE [dbo].[ConsultationRequests] CHECK CONSTRAINT [CK_Consultation_Status]
GO
ALTER TABLE [dbo].[OrderDetails]  WITH CHECK ADD CHECK  (([quantity]>(0)))
GO
ALTER TABLE [dbo].[OrderDetails]  WITH CHECK ADD CHECK  (([unit_price]>=(0)))
GO
ALTER TABLE [dbo].[Orders]  WITH CHECK ADD CHECK  (([order_channel]='POS' OR [order_channel]='ONLINE'))
GO
ALTER TABLE [dbo].[Orders]  WITH CHECK ADD CHECK  (([status]='CANCELLED' OR [status]='COMPLETED' OR [status]='SHIPPING' OR [status]='CONFIRMED' OR [status]='PENDING_APPROVAL' OR [status]='PENDING'))
GO
ALTER TABLE [dbo].[Orders]  WITH CHECK ADD  CONSTRAINT [CK_Orders_PaymentMethod] CHECK  (([payment_method]='BANK_TRANSFER' OR [payment_method]='COD'))
GO
ALTER TABLE [dbo].[Orders] CHECK CONSTRAINT [CK_Orders_PaymentMethod]
GO
ALTER TABLE [dbo].[Orders]  WITH CHECK ADD  CONSTRAINT [CK_Orders_PaymentStatus] CHECK  (([payment_status]='PAID' OR [payment_status]='UNPAID'))
GO
ALTER TABLE [dbo].[Orders] CHECK CONSTRAINT [CK_Orders_PaymentStatus]
GO
ALTER TABLE [dbo].[Products]  WITH CHECK ADD CHECK  (([price]>=(0)))
GO
ALTER TABLE [dbo].[Products]  WITH CHECK ADD CHECK  (([stock_quantity]>=(0)))
GO
ALTER TABLE [dbo].[Promotions]  WITH CHECK ADD CHECK  (([discount_type]='AMOUNT' OR [discount_type]='PERCENT'))
GO
ALTER TABLE [dbo].[Promotions]  WITH CHECK ADD CHECK  (([discount_value]>(0)))
GO
ALTER TABLE [dbo].[Promotions]  WITH CHECK ADD  CONSTRAINT [CK_Promotions_Date] CHECK  (([end_date]>=[start_date]))
GO
ALTER TABLE [dbo].[Promotions] CHECK CONSTRAINT [CK_Promotions_Date]
GO
ALTER TABLE [dbo].[Reviews]  WITH CHECK ADD CHECK  (([rating]>=(1) AND [rating]<=(5)))
GO
ALTER TABLE [dbo].[StockAudits]  WITH CHECK ADD  CONSTRAINT [CK_StockAudits_Actual] CHECK  (([actual_quantity]>=(0)))
GO
ALTER TABLE [dbo].[StockAudits] CHECK CONSTRAINT [CK_StockAudits_Actual]
GO
ALTER TABLE [dbo].[StockReceiptDetails]  WITH CHECK ADD CHECK  (([import_price]>=(0)))
GO
ALTER TABLE [dbo].[StockReceiptDetails]  WITH CHECK ADD CHECK  (([quantity]>(0)))
GO
ALTER TABLE [dbo].[StockReceipts]  WITH CHECK ADD CHECK  (([status]='CANCELLED' OR [status]='RECEIVED' OR [status]='PENDING'))
GO
ALTER TABLE [dbo].[Suppliers]  WITH CHECK ADD CHECK  (([debt_amount]>=(0)))
GO
ALTER TABLE [dbo].[WarrantyRequests]  WITH CHECK ADD CHECK  (([status]='REJECTED' OR [status]='RETURNED' OR [status]='DONE' OR [status]='PROCESSING' OR [status]='RECEIVED'))
GO
ALTER TABLE [dbo].[WarrantyRequests]  WITH CHECK ADD  CONSTRAINT [CK_Warranty_RequestType] CHECK  (([request_type]='RETURN_COMPLEX' OR [request_type]='RETURN_BASIC' OR [request_type]='WARRANTY'))
GO
ALTER TABLE [dbo].[WarrantyRequests] CHECK CONSTRAINT [CK_Warranty_RequestType]
GO
USE [master]
GO
ALTER DATABASE [QLBHDTnew] SET  READ_WRITE 
GO

