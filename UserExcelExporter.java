package ceb.util;

import ceb.model.User;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFFont;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.IOException;
import java.io.OutputStream;
import java.util.List;

public class UserExcelExporter {
    private XSSFWorkbook workbook;
    private XSSFSheet sheet;
    private List<User> listUsers;

    public UserExcelExporter(List<User> listUsers) {
        this.listUsers = listUsers;
        workbook = new XSSFWorkbook();
    }

    private void writeHeaderLine() {
        sheet = workbook.createSheet("Danh_Sach_Khach_Hang");
        Row row = sheet.createRow(0);

        CellStyle style = workbook.createCellStyle();
        XSSFFont font = workbook.createFont();
        font.setBold(true);
        font.setFontHeight(13);
        style.setFont(font);
        style.setAlignment(HorizontalAlignment.CENTER); // Căn giữa tiêu đề

        createCell(row, 0, "ID", style);      
        createCell(row, 1, "Tên Đăng Nhập", style);       
        createCell(row, 2, "Họ và Tên", style);    
        createCell(row, 3, "Địa Chỉ", style);
        createCell(row, 4, "Phân Quyền", style);
        createCell(row, 5, "Định Mức (m³)", style);
    }

    private void createCell(Row row, int columnCount, Object value, CellStyle style) {
        sheet.autoSizeColumn(columnCount);
        Cell cell = row.createCell(columnCount);
        
        // CHUẨN HỌC THUẬT: Gom chung Long, Integer, Double... về lớp cha Number 
        // Sau đó gọi .doubleValue() để truyền vào setCellValue() một cách an toàn và đúng bản chất thư viện POI.
        if (value instanceof Number) {
            cell.setCellValue(((Number) value).doubleValue());
        } else if (value instanceof Boolean) {
            cell.setCellValue((Boolean) value);
        } else {
            cell.setCellValue(value != null ? value.toString() : "");
        }
        cell.setCellStyle(style);
    }

    private void writeDataLines() {
        int rowCount = 1;
        CellStyle style = workbook.createCellStyle();
        XSSFFont font = workbook.createFont();
        font.setFontHeight(12);
        style.setFont(font);

        for (User user : listUsers) {
            Row row = sheet.createRow(rowCount++);
            int columnCount = 0;

            createCell(row, columnCount++, user.getId(), style);
            createCell(row, columnCount++, user.getUsername(), style);
            createCell(row, columnCount++, user.getFullName(), style);
            createCell(row, columnCount++, user.getAddress(), style);
            
            String roleName = "ADMIN".equals(user.getRole()) ? "Quản trị viên" : "Khách hàng";
            createCell(row, columnCount++, roleName, style);
            createCell(row, columnCount++, user.getQuota(), style);
        }
    }

    // Ghi dữ liệu vào luồng đầu ra
    public void export(OutputStream outputStream) throws IOException {
        writeHeaderLine();
        writeDataLines();
        workbook.write(outputStream);
        workbook.close();
    }

    // Getters & Setters
    public XSSFWorkbook getWorkbook() {
        return workbook;
    }

    public void setWorkbook(XSSFWorkbook workbook) {
        this.workbook = workbook;
    }

    public List<User> getListUsers() {
        return listUsers;
    }

    public void setListUsers(List<User> listUsers) {
        this.listUsers = listUsers;
    }
}