package com.extended.ram;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.*;

public class ExtendedRamMap {

    Map<String, String> map = new HashMap<>();
    int maxMemorySize = 10;

    public static void main(String[] args) throws IOException {
        ExtendedRamMap extendedRamMap = new ExtendedRamMap();
        extendedRamMap.createTable();
        extendedRamMap.addDummyData();
        System.out.println("added dummy entries");
        BufferedReader br = new BufferedReader(new InputStreamReader(System.in));
        while(true){
            String input = br.readLine();
            if(input.equals("putKey")){
                String str[] = br.readLine().split(" ");
                extendedRamMap.putKey(str[0], str[1]);
            }
            else if(input.equals("get")){
                String key = br.readLine();
                System.out.println(extendedRamMap.get(key));
            }
            else if(input.equals("remove")){
                String key = br.readLine();
                extendedRamMap.remove(key);
            }
            else{
                System.out.println("use putKey, get, remove");
            }
        }

    }

    void addDummyData(){
        for(int i =0;i<maxMemorySize + 1000;i++){
            String key = "key_"+i;
            String value = "value_"+i;
            putKey(key, value);
        }
    }

    public void putKey(String key, String value){
        if(map.containsKey(key)){
            map.put(key, value);
        }
        else{
            if(map.size() > maxMemorySize){
                if(getFromDb(key) != null){
                    updateDb(key, value);
                }
                else{
                    insertDb(key, value);
                }
            }
            else{
                deleteFromDb(key);
                map.put(key, value);
            }
        }
    }

    void createTable(){
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite:sample.db");
             Statement statement = connection.createStatement();)
        {
            statement.setQueryTimeout(30);  // set timeout to 30 sec.

            statement.executeUpdate("drop table if exists extended_map");
            statement.executeUpdate("create table extended_map (id integer PRIMARY KEY AUTOINCREMENT, " +
                    "key varchar(100) not null, value varchar(100) not null)");
            statement.executeUpdate("INSERT INTO sqlite_sequence (name, seq) VALUES ('extended_map'," +maxMemorySize+")");
            statement.executeUpdate("create unique index idx_key on extended_map(key)");
        }
        catch(SQLException e)
        {
            e.printStackTrace(System.err);
        }
    }

    public String get(String key){
        if(map.get(key) != null){
            return map.get(key);
        }
        else{
            return getFromDb(key);
        }
    }

    public void remove(String key){
        if(map.containsKey(key)){
            map.remove(key);
        }
        else{
            deleteFromDb(key);
        }
    }

    public String getFromDb(String key){
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite:sample.db");
             Statement statement = connection.createStatement();)
        {
            System.out.println("Peeking from Db");
            ResultSet rs = statement.executeQuery("select * from extended_map where key = '" + key+"'");
            if(rs.next()){
                return rs.getString("value");
            }
            System.out.println("Not found in DB");
        }catch (Exception e){
            e.printStackTrace(System.err);
        }
        return null;
    }

    public void updateDb(String key, String value){
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite:sample.db");
             Statement statement = connection.createStatement();)
        {
            System.out.println("Updating Db");
            statement.executeUpdate("update extended_map SET value = '" + value +"'"+ " where key = '" + key+"'");
        }catch (Exception e){
            e.printStackTrace(System.err);
        }
    }

    public void insertDb(String key, String value){
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite:sample.db");
             Statement statement = connection.createStatement();)
        {
            System.out.println("inserting in Db");
            statement.executeUpdate("insert into extended_map (key, value) values ('" + key +"','"+ value+"')");
        }catch (Exception e){
            e.printStackTrace(System.err);
        }
    }

    public void deleteFromDb(String key){
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite:sample.db");
             Statement statement = connection.createStatement();)
        {
            System.out.println("delete from in Db");
            int count = statement.executeUpdate("delete from extended_map where key = '"+key+"'");
            System.out.println("Deleted " + count +" rows");
        }catch (Exception e){
            e.printStackTrace(System.err);
        }
    }
}
