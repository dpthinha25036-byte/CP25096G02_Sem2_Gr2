package ctv.warehouse;

import ctv.gui.DataTable;
import ctv.gui.Responsive;
import ctv.gui.Ui;
import ctv.model.Models.Location;
import ctv.model.Models.LocationRow;
import ctv.model.Models.Warehouse;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;

/** frmLocation (Form 05 – 5.17) – quản lý vị trí lưu trữ trong kho (3.2.6, 3.2.10). */
public class LocationPanel extends BorderPane {
    private final LookupDAO dao = new LookupDAO();
    private final TextField txtSearch = Ui.searchPlain(30, "Tìm theo mã vị trí hoặc tên thiết bị...");
    private final ComboBox<Object> cboWarehouse = new ComboBox<>();
    private final DataTable table = Ui.table("#", "Kho", "Mã vị trí", "Mô tả", "Thiết bị lưu trữ", "Số lượng", "Thao tác");
    private final Label lblWarehouse = new Label("0"), lblLocation = new Label("0"), lblUsed = new Label("0"), lblEmpty = new Label("0");
    private List<LocationRow> current = List.of();
    private java.util.Set<Integer> mine = java.util.Set.of();

    public LocationPanel() {
        Ui.Content root = Ui.contentPanel();
        setCenter(root);

        Button btnRefresh = Ui.secondary("Làm mới");
        Button btnAdd = Ui.primary("Thêm vị trí", "plus");
        Button btnSearch = Ui.primary("Tìm kiếm");
        Ui.translateCells(cboWarehouse);
        Ui.size(cboWarehouse, 170, Ui.TOOLBAR_H);

        Node bar = Ui.searchBar(txtSearch, cboWarehouse, btnSearch);

        Responsive.Grid cards = new Responsive.Grid(4, 12, 215, 0);
        cards.add(Ui.statCard("Số kho", lblWarehouse, Ui.CARD_COLORS[0]));
        cards.add(Ui.statCard("Số vị trí", lblLocation, Ui.CARD_COLORS[1]));
        cards.add(Ui.statCard("Vị trí đang dùng", lblUsed, Ui.CARD_COLORS[2]));
        cards.add(Ui.statCard("Vị trí trống", lblEmpty, Ui.CARD_COLORS[3]));

        root.north(Ui.stack(
                Ui.header("map-pin", "Quản lý vị trí kho", "Danh sách kho, vị trí và số lượng thiết bị tại từng vị trí", btnRefresh, btnAdd),
                bar, cards));
        root.center(Ui.scroll(table));
        table.installActions(6, false,
                () -> { Location l = selected(); if (l != null) showDialog(l); },
                this::deleteSelected,
                idx -> idx < current.size() && mine.contains(current.get(idx).location().id()));   // chỉ người thêm vị trí mới được sửa / xóa

        loadWarehouses();
        btnSearch.setOnAction(e -> reload());
        txtSearch.setOnAction(e -> reload());
        cboWarehouse.setOnAction(e -> reload());
        btnRefresh.setOnAction(e -> { txtSearch.setText(""); loadWarehouses(); reload(); });
        btnAdd.setOnAction(e -> showDialog(null));
        reload();
    }

    private void loadWarehouses() {
        Ui.safe(this, () -> {
            List<Object> items = new ArrayList<>();
            items.add("Tất cả kho");
            items.addAll(dao.warehouses());
            cboWarehouse.getItems().setAll(items);
            cboWarehouse.getSelectionModel().selectFirst();
        });
    }

    private Integer warehouseId() {
        return cboWarehouse.getValue() instanceof Warehouse w ? w.id() : null;
    }

    private void reload() {
        Ui.safe(this, () -> {
            current = dao.locationStock(warehouseId(), txtSearch.getText());
            mine = ctv.util.Ownership.mine(ctv.util.Ownership.Kind.LOCATION, current, lr -> lr.location().id());
            table.setRowCount(0);
            int i = 1;
            for (LocationRow r : current) {
                Location l = r.location();
                table.addRow(i++, l.warehouseName(), l.code(), l.description(),
                        r.equipmentName() == null ? "-" : r.equipmentName(), r.quantity(), "");
            }
            refreshCards();
        });
    }

    /** Thẻ thống kê tính trên toàn bộ kho, không phụ thuộc ô tìm kiếm. */
    private void refreshCards() {
        List<LocationRow> everything = dao.locationStock(null, null);
        Set<Integer> all = new HashSet<>(), used = new HashSet<>();
        for (LocationRow r : everything) {
            all.add(r.location().id());
            if (r.quantity() > 0) used.add(r.location().id());
        }
        lblWarehouse.setText(String.valueOf(dao.warehouses().size()));
        lblLocation.setText(String.valueOf(all.size()));
        lblUsed.setText(String.valueOf(used.size()));
        lblEmpty.setText(String.valueOf(all.size() - used.size()));
    }

    private void deleteSelected() {
        Location l = selected();
        if (l != null && Ui.confirm(this, "Xóa vị trí " + l + "?")) Ui.safe(this, () -> { dao.deleteLocation(l.id()); reload(); });
    }

    private Location selected() {
        int r = table.getSelectedRow();
        if (r < 0) { Ui.error(this, "Hãy chọn một vị trí trong bảng."); return null; }
        return current.get(table.convertRowIndexToModel(r)).location();
    }

    private void showDialog(Location l) {
        List<Warehouse> whs = dao.warehouses();
        ComboBox<Warehouse> warehouseBox = Ui.combo(whs);
        TextField code = Ui.text(14), desc = Ui.text(14);
        if (l != null) {
            code.setText(l.code()); desc.setText(l.description());
            for (Warehouse w : whs) if (w.id() == l.warehouseId()) warehouseBox.setValue(w);
            warehouseBox.setDisable(true);
        }
        GridPane f = Ui.form(2, new Node[]{Ui.required("Kho"), Ui.required("Mã vị trí"), Ui.caption("Mô tả")},
                new Node[]{warehouseBox, code, desc});
        Ui.dialog(this, l == null ? "Thêm vị trí" : "Sửa vị trí", f, () -> {
            if (code.getText().isBlank()) throw new ctv.util.BusinessException("Mã vị trí không được để trống.");
            if (l == null) dao.insertLocation(warehouseBox.getValue().id(), code.getText().trim(), desc.getText().trim());
            else dao.updateLocation(l.id(), code.getText().trim(), desc.getText().trim());
            loadWarehouses();
            reload();
        });
    }
}
