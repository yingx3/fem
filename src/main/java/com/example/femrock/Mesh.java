package main.java.com.example.femrock;

import java.util.*;
public class Mesh {
    public final List<Node> nodes = new ArrayList<>(); // indexed by node id (assumed 0..n-1)
    public final List<Element> elements = new ArrayList<>();
    public final Map<String, Material> materials = new HashMap<>();
    public void addNode(Node n){ nodes.add(n); }
    public void addElement(Element e){ elements.add(e); }
    public void addMaterial(Material m){ materials.put(m.id,m); }
}

