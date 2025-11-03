package main.java.com.example.femrock;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.*;
import java.util.*;

/**
 * 将 FEM 结果导出为 JSON（nodes + failedElements）并额外生成 CSV（便于 UE DataTable 导入）
 */
public class ResultExporter {

    /**
     * 导出结果
     * @param U 全局位移数组（长度 = mesh.nodes.size()*3），允许为 null
     * @param mesh 网格对象（包含 mesh.nodes 列表）
     * @param failedElements 失败单元列表，允许为 null
     * @param outputPath 输出路径，例如 "results/fem_output.json"
     * @throws Exception 写文件或序列化失败抛出异常
     */
    public static void exportResults(double[] U, Mesh mesh, List<Integer> failedElements, String outputPath) throws Exception {
        if (mesh == null) throw new IllegalArgumentException("mesh 不能为 null");

        List<Map<String, Object>> nodeResults = new ArrayList<>();
        List<?> nodes = mesh.nodes; // 使用通配类型，避免直接引用 Node 导致的编译问题

        // === 构造节点数据 ===
        for (int i = 0; i < nodes.size(); i++) {
            Object obj = nodes.get(i);
            Map<String, Object> nm = new LinkedHashMap<>();

            try {
                Class<?> cls = obj.getClass();

                // id
                Object idVal;
                try {
                    idVal = cls.getField("id").get(obj);
                } catch (NoSuchFieldException nsf) {
                    try { idVal = cls.getField("ID").get(obj); } catch (Exception e) { idVal = i; }
                }
                nm.put("id", idVal);

                // x,y,z
                double x = getDoubleFieldSafe(cls, obj, "x", "X", "px");
                double y = getDoubleFieldSafe(cls, obj, "y", "Y", "py");
                double z = getDoubleFieldSafe(cls, obj, "z", "Z", "pz");
                nm.put("x", x);
                nm.put("y", y);
                nm.put("z", z);

                // 位移 ux,uy,uz
                if (U != null && U.length >= (i*3 + 3)) {
                    nm.put("ux", U[i*3 + 0]);
                    nm.put("uy", U[i*3 + 1]);
                    nm.put("uz", U[i*3 + 2]);
                } else {
                    nm.put("ux", 0.0);
                    nm.put("uy", 0.0);
                    nm.put("uz", 0.0);
                }

            } catch (Exception ex) {
                nm.put("id", i);
                nm.put("x", 0.0);
                nm.put("y", 0.0);
                nm.put("z", 0.0);
                nm.put("ux", 0.0);
                nm.put("uy", 0.0);
                nm.put("uz", 0.0);
            }

            nodeResults.add(nm);
        }

        // === JSON 导出 ===
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("nodes", nodeResults);
        out.put("failedElements", failedElements == null ? new ArrayList<Integer>() : failedElements);

        File outFile = new File(outputPath);
        File parent = outFile.getParentFile();
        if (parent != null && !parent.exists()) parent.mkdirs();

        ObjectMapper mapper = new ObjectMapper();
        mapper.writerWithDefaultPrettyPrinter().writeValue(outFile, out);
        System.out.println("✅ JSON exported to: " + outFile.getAbsolutePath());

        // === CSV 导出（UE DataTable 可直接导入） ===
        exportNodesCSV(nodeResults, "results/nodes.csv");
        exportFailedCSV(failedElements, "results/failedElements.csv");
    }

    // ========================
    // === CSV 导出函数部分 ===
    // ========================

    private static void exportNodesCSV(List<Map<String, Object>> nodes, String filePath) throws IOException {
        File dir = new File("results");
        if (!dir.exists()) dir.mkdirs();

        try (BufferedWriter w = new BufferedWriter(new FileWriter(filePath))) {
            w.write("id,x,y,z,ux,uy,uz\n");
            for (Map<String, Object> n : nodes) {
                w.write(String.format("%s,%.6f,%.6f,%.6f,%.6e,%.6e,%.6e\n",
                        n.get("id"),
                        ((Number)n.get("x")).doubleValue(),
                        ((Number)n.get("y")).doubleValue(),
                        ((Number)n.get("z")).doubleValue(),
                        ((Number)n.get("ux")).doubleValue(),
                        ((Number)n.get("uy")).doubleValue(),
                        ((Number)n.get("uz")).doubleValue()
                ));
            }
        }
        System.out.println("✅ nodes.csv exported for UE DataTable");
    }

    private static void exportFailedCSV(List<Integer> failedElements, String filePath) throws IOException {
        File dir = new File("results");
        if (!dir.exists()) dir.mkdirs();

        try (BufferedWriter w = new BufferedWriter(new FileWriter(filePath))) {
            w.write("element_id\n");
            if (failedElements != null) {
                for (int id : failedElements) {
                    w.write(id + "\n");
                }
            }
        }
        System.out.println("✅ failedElements.csv exported for UE DataTable");
    }

    // === 反射字段读取 ===
    private static double getDoubleFieldSafe(Class<?> cls, Object obj, String... names) {
        for (String n : names) {
            try {
                java.lang.reflect.Field f = cls.getField(n);
                Object v = f.get(obj);
                if (v instanceof Number) return ((Number) v).doubleValue();
                if (v instanceof String) return Double.parseDouble((String) v);
            } catch (Exception ignored) { }
        }
        // 尝试 getter
        for (String n : names) {
            String mname = "get" + Character.toUpperCase(n.charAt(0)) + n.substring(1);
            try {
                java.lang.reflect.Method m = cls.getMethod(mname);
                Object v = m.invoke(obj);
                if (v instanceof Number) return ((Number) v).doubleValue();
                if (v instanceof String) return Double.parseDouble((String) v);
            } catch (Exception ignored) { }
        }
        return 0.0;
    }
}
