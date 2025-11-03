package main.java.com.example.femrock;


import org.ejml.simple.SimpleMatrix;
import java.util.*;

/**
 * 组装 K, F, 施加边界条件, 求解 Ku=F, 计算简单失稳判据。
 */
public class FEMSolver {
    private final Mesh mesh;
    private final List<Load> loads;
    private final List<BoundaryCondition> bcs;
    private final Environment env;
    private final Map<Integer,Double> elementScale;
    public FEMSolver(Mesh mesh, List<Load> loads, List<BoundaryCondition> bcs, Environment env, Map<Integer,Double> elementScale){
        this.mesh=mesh; this.loads=loads; this.bcs=bcs; this.env=env; this.elementScale=elementScale;
    }

    public double[] solve(){
        int nNodes = mesh.nodes.size();
        int dof = nNodes*3;
        SimpleMatrix K = new SimpleMatrix(dof, dof);
        SimpleMatrix F = new SimpleMatrix(dof,1);
        // assemble
        for(Element el : mesh.elements){

            Material mat = mesh.materials.get(el.materialId);
            double scale = elementScale.getOrDefault(el.id, 1.0) * env.stiffnessScaleByEnv();
            SimpleMatrix Ke = el.computeKe(mesh.nodes, mat, scale);
            // scatter to K
            for(int a=0;a<4;a++){
                int na = el.nodeIds[a];
                for(int b=0;b<4;b++){
                    int nb = el.nodeIds[b];
                    for(int i=0;i<3;i++){
                        for(int j=0;j<3;j++){
                            int row = na*3 + i;
                            int col = nb*3 + j;
                            double val = Ke.get(a*3+i, b*3+j);
                            K.set(row, col, K.get(row,col)+val);
                        }
                    }
                }
            }
        }
        // assemble F
        for(Load ld : loads){
            int idx = ld.nodeId*3;
            F.set(idx+0,0, F.get(idx+0,0)+ld.fx);
            F.set(idx+1,0, F.get(idx+1,0)+ld.fy);
            F.set(idx+2,0, F.get(idx+2,0)+ld.fz);
        }

        // apply BCs: strong dirichlet via large penalty or matrix reduce. We'll do elimination: modify K and F.
        boolean[] fixed = new boolean[dof];
        for(BoundaryCondition bc : bcs){
            int idx = bc.nodeId*3;
            if(bc.ux) fixed[idx]=true;
            if(bc.uy) fixed[idx+1]=true;
            if(bc.uz) fixed[idx+2]=true;
        }
        // elimination: create free index mapping
        int[] map = new int[dof];
        Arrays.fill(map,-1);
        int freeCount=0;
        for(int i=0;i<dof;i++) if(!fixed[i]) map[i]=freeCount++;
        // build Kff and Ff
        SimpleMatrix Kff = new SimpleMatrix(freeCount, freeCount);
        SimpleMatrix Ff = new SimpleMatrix(freeCount,1);
        for(int i=0;i<dof;i++){
            if(fixed[i]) continue;
            int ii = map[i];
            Ff.set(ii,0, F.get(i,0));
            for(int j=0;j<dof;j++){
                if(fixed[j]) continue;
                int jj = map[j];
                Kff.set(ii,jj, K.get(i,j));
            }
        }
        // solve Kff * uf = Ff
        SimpleMatrix uf;
        try{
            uf = Kff.solve(Ff);
        }catch(Exception ex){
            throw new RuntimeException("Linear solve failed: "+ex.getMessage(), ex);
        }

        // reconstruct full displacement
        double[] U = new double[dof];
        for(int i=0;i<dof;i++){
            if(fixed[i]) U[i]=0.0;
            else U[i] = uf.get(map[i],0);
        }

        // post-process: compute element vonMises approx and compare to strength
        List<Integer> failedElems = new ArrayList<>();
        for(Element el : mesh.elements){
            // gather element displacement 12x1
            SimpleMatrix ed = new SimpleMatrix(12,1);
            for(int a=0;a<4;a++){
                int nid = el.nodeIds[a];
                ed.set(a*3+0,0, U[nid*3+0]);
                ed.set(a*3+1,0, U[nid*3+1]);
                ed.set(a*3+2,0, U[nid*3+2]);
            }
            double stressIndicator = el.computeVonMises(ed, mesh.nodes);
            Material m = mesh.materials.get(el.materialId);
            // Convert indicator to stress by scaling with E/(1+nu) approx:
            double approxStress = stressIndicator * m.E / (1.0 + m.nu);
            if(approxStress > m.strength){
                failedElems.add(el.id);
            }
        }
        // ✅ 将结果保存到类成员变量中
        failedElements.clear();
        failedElements.addAll(failedElems);
        // print basic report
        System.out.println("Displacement summary (first 10 dof):");
        for(int i=0;i<Math.min(10,U.length);i++) System.out.printf("U[%d]=%.6e\n", i, U[i]);
        System.out.println("Failed elements (potential collapse): " + failedElems);
        return U;
    }
    private final List<Integer> failedElements = new ArrayList<>();
    public List<Integer> getFailedElements() {
        return Collections.unmodifiableList(failedElements);
    }
}
