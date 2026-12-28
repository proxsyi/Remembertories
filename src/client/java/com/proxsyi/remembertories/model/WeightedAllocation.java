package com.proxsyi.remembertories.model;

import java.util.Arrays;

/** Maximum-benefit capacity assignment; residual paths can correct earlier choices.
 * Small fixed inventory graph, integer capacities, no model or item-ID assumptions. */
public final class WeightedAllocation {
    private WeightedAllocation(){}
    public static long benefit(int score,int tie){
        if(score<=0)return 0;
        long tier=score>=100_000?1L<<44:score>=50_000?1L<<36:score>=20_000?1L<<28:1L<<20;
        return tier+(long)score*64+Math.clamp(tie,0,63);
    }
    public static int[][] solve(int[] supply,int[] demand,long[][] benefit){
        int a=supply.length,b=demand.length,n=a+b+2,source=n-2,sink=n-1;
        var capacity=new int[n][n];
        var cost=new long[n][n];
        for(int i=0;i<a;i++)capacity[source][i]=Math.max(0,supply[i]);
        for(int j=0;j<b;j++)capacity[a+j][sink]=Math.max(0,demand[j]);
        for(int i=0;i<a;i++)for(int j=0;j<b;j++)if(supply[i]>0&&demand[j]>0&&benefit[i][j]>0){
            capacity[i][a+j]=Math.min(supply[i],demand[j]);
            cost[i][a+j]=-benefit[i][j];cost[a+j][i]=benefit[i][j];
        }
        // Initial shortest-path potentials on the forward acyclic graph.
        long[] potential=new long[n];
        for(int j=0;j<b;j++)for(int i=0;i<a;i++)if(capacity[i][a+j]>0)
            potential[a+j]=Math.min(potential[a+j],cost[i][a+j]);
        for(int j=0;j<b;j++)if(demand[j]>0)potential[sink]=Math.min(potential[sink],potential[a+j]);
        final long inf=Long.MAX_VALUE/4;
        for(;;){
            long[] distance=new long[n];Arrays.fill(distance,inf);distance[source]=0;
            int[] parent=new int[n];Arrays.fill(parent,-1);
            boolean[] visited=new boolean[n];
            for(int step=0;step<n;step++){
                int at=-1;
                for(int i=0;i<n;i++)if(!visited[i]&&distance[i]<inf&&(at<0||distance[i]<distance[at]))at=i;
                if(at<0)break;
                visited[at]=true;
                for(int to=0;to<n;to++)if(capacity[at][to]>0&&!visited[to]){
                    long next=distance[at]+cost[at][to]+potential[at]-potential[to];
                    if(next<distance[to]){distance[to]=next;parent[to]=at;}
                }
            }
            if(parent[sink]<0||distance[sink]-potential[source]+potential[sink]>=0)break;
            for(int i=0;i<n;i++)if(distance[i]<inf)potential[i]+=distance[i];
            int count=Integer.MAX_VALUE;
            for(int at=sink;at!=source;at=parent[at])count=Math.min(count,capacity[parent[at]][at]);
            for(int at=sink;at!=source;at=parent[at]){capacity[parent[at]][at]-=count;capacity[at][parent[at]]+=count;}
        }
        int[][] assigned=new int[a][b];
        for(int i=0;i<a;i++)for(int j=0;j<b;j++)assigned[i][j]=capacity[a+j][i];
        return assigned;
    }
}
