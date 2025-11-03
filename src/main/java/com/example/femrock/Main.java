package main.java.com.example.femrock;

import java.util.*;
public class Main {
    public static void main(String[] args) {
        if(args.length<1){
            System.out.println("Usage: java -jar fem-rock.jar mesh_input.json");
            return;
        }
        String file = args[0];
        InputParser p = new InputParser();
        List<Load> loads = new ArrayList<>();
        List<BoundaryCondition> bcs = new ArrayList<>();
        Environment[] envOut = new Environment[1];
        Map<Integer,Double> elemScale = new HashMap<>();
        Mesh mesh = p.loadFromFile(file, loads, bcs, envOut, elemScale);
        FEMSolver solver = new FEMSolver(mesh, loads, bcs, envOut[0], elemScale);
        double[] U = solver.solve();
        // optionally write U to file, TODO
        List<Integer> failedElements = solver.getFailedElements(); // 确保 FEMSolver 有此方法
        try {
            ResultExporter.exportResults(U, mesh, failedElements, "results/fem_output.json");
        } catch (Exception e) {
            e.printStackTrace();
        }

    }
}
