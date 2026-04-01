-- Kích hoạt tính năng kiểm tra khóa ngoại (Foreign Key) trong SQLite

PRAGMA foreign_keys = ON;

-- 1. ThongTinDangNhap
CREATE TABLE ThongTinDangNhap (
    MaThongTinDangNhap TEXT PRIMARY KEY,
    TaiKhoan TEXT NOT NULL,
    MatKhau TEXT NOT NULL,
    QuyenQuanLy INTEGER NOT NULL -- 1 = NhanVien, 0 = NguoiDoc
);

-- 2. TacGia
CREATE TABLE TacGia (
    MaTacGia TEXT PRIMARY KEY,
    HoTen TEXT NOT NULL
);

-- 3. TheLoai (Tạo trước bảng Sach)
CREATE TABLE TheLoai (
    MaTheLoai TEXT PRIMARY KEY,
    TenTheLoai TEXT NOT NULL
);

-- 4. NhanVien
CREATE TABLE NhanVien (
    MaNhanVien TEXT PRIMARY KEY,
    HoTen TEXT NOT NULL,
    Dob TEXT,
    NgayBatDau TEXT,
    NgayKetThuc TEXT,
    MaThongTinDangNhap TEXT,
    CONSTRAINT FK_NhanVien_Login FOREIGN KEY (MaThongTinDangNhap)
        REFERENCES ThongTinDangNhap(MaThongTinDangNhap)
);

-- 5. NguoiDoc
CREATE TABLE NguoiDoc (
    MaNguoiDoc TEXT PRIMARY KEY,
    HoTen TEXT NOT NULL,
    MaThongTinDangNhap TEXT,
    CONSTRAINT FK_NguoiDoc_Login FOREIGN KEY (MaThongTinDangNhap)
        REFERENCES ThongTinDangNhap(MaThongTinDangNhap)
);

-- 6. Sach
CREATE TABLE Sach (
    MaSach TEXT PRIMARY KEY,
    TenSach TEXT NOT NULL,
    MaTheLoai TEXT,
    MaTacGia TEXT,
    NamXuatBan INTEGER,
    CONSTRAINT FK_Sach_TacGia FOREIGN KEY (MaTacGia)
        REFERENCES TacGia(MaTacGia),
    CONSTRAINT FK_Sach_TheLoai FOREIGN KEY (MaTheLoai)
        REFERENCES TheLoai(MaTheLoai) -- Đã bổ sung thêm khóa ngoại cho Thể Loại
);

-- ==========================================
-- INSERT DỮ LIỆU
-- ==========================================

-- ThongTinDangNhap
INSERT INTO ThongTinDangNhap (MaThongTinDangNhap, TaiKhoan, MatKhau, QuyenQuanLy) VALUES
('DN0000001', 'admin1', 'pass1', 1),
('DN0000002', 'admin2', 'pass2', 1),
('DN0000003', 'user1', 'pass3', 0),
('DN0000004', 'user2', 'pass4', 0),
('DN0000005', 'user3', 'pass5', 0);

-- TacGia
INSERT INTO TacGia (MaTacGia, HoTen) VALUES
('TG00001', 'Nguyễn Nhật Ánh'),
('TG00002', 'Tô Hoài'),
('TG00003', 'Nam Cao'),
('TG00004', 'Xuân Diệu'),
('TG00005', 'Hồ Chí Minh');

-- TheLoai (Insert trước bảng Sách để không vi phạm khóa ngoại)
INSERT INTO TheLoai (MaTheLoai, TenTheLoai) VALUES
('TL00001', 'Thiếu nhi'),
('TL00002', 'Phiêu lưu'),
('TL00003', 'Văn học hiện thực'),
('TL00004', 'Thơ ca'),
('TL00005', 'Chính trị - lịch sử');

-- NhanVien
INSERT INTO NhanVien (MaNhanVien, HoTen, Dob, NgayBatDau, NgayKetThuc, MaThongTinDangNhap) VALUES
('NV00001', 'Trần Văn A', '1990-01-01', '2020-01-01', NULL, 'DN0000001'),
('NV00002', 'Lê Thị B', '1992-02-02', '2021-03-01', NULL, 'DN0000002'),
('NV00003', 'Phạm Văn C', '1988-03-03', '2019-05-01', NULL, 'DN0000001'),
('NV00004', 'Hoàng Thị D', '1995-04-04', '2022-06-01', NULL, 'DN0000002'),
('NV00005', 'Võ Văn E', '1993-05-05', '2023-01-01', NULL, 'DN0000001');

-- NguoiDoc
INSERT INTO NguoiDoc (MaNguoiDoc, HoTen, MaThongTinDangNhap) VALUES
('ND00001', 'Nguyễn Văn F', 'DN0000003'),
('ND00002', 'Trần Thị G', 'DN0000004'),
('ND00003', 'Lê Văn H', 'DN0000005'),
('ND00004', 'Phạm Thị I', 'DN0000003'),
('ND00005', 'Hoàng Văn K', 'DN0000004');

-- Sach
INSERT INTO Sach (MaSach, TenSach, MaTheLoai, MaTacGia, NamXuatBan) VALUES
('S00001', 'Mắt Biếc', 'TL00001', 'TG00001', 1990),
('S00002', 'Dế Mèn Phiêu Lưu Ký', 'TL00002', 'TG00002', 1941),
('S00003', 'Chí Phèo', 'TL00003', 'TG00003', 1941),
('S00004', 'Thơ Thơ', 'TL00004', 'TG00004', 1938),
('S00005', 'Nhật Ký Trong Tù', 'TL00005', 'TG00005', 1942);