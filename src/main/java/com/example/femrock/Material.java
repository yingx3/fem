package main.java.com.example.femrock;

public class Material {
    public final String id;
    public final double E; // Young's modulus (Pa)
    public final double nu; // Poisson's ratio
    public final double strength; // simple tensile/compressive strength (Pa)
    public Material(String id, double E, double nu, double strength){
        this.id=id; this.E=E; this.nu=nu; this.strength = strength;
    }
}
