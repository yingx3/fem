package main.java.com.example.femrock;

public class BoundaryCondition {
    public final int nodeId;
    public final boolean ux, uy, uz;

    public BoundaryCondition(int nodeId, boolean ux, boolean uy, boolean uz) {
        this.nodeId = nodeId;
        this.ux = ux;
        this.uy = uy;
        this.uz = uz;
    }
}