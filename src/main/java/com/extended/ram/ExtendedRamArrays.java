package com.extended.ram;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

public class ExtendedRamArrays {
    int maxInMemorySize = 100000;
    private String tableName = "extended_array";

    public static void main(String[] args) throws IOException {
        ExtendedRamArrays obj = new ExtendedRamArrays();
        obj.createTable();
        int arr[] = obj.createDummyArrays(10000000);
        System.out.println("Created data. Please proceed with operation");
        BufferedReader br = new BufferedReader(new InputStreamReader(System.in));
        while (true) {
            try {
                String op = br.readLine();
                if (op.equals("insertAtEnd")) {
                    int value = Integer.parseInt(br.readLine());
                    obj.insertAtEnd(value);
                }
                else if(op.equals("queryAllFromDb")){
                    obj.queryAllFromDb();
                }else if (op.equals("insertAtIndex")) {
                    String str[] = br.readLine().split(" ");
                    int index = Integer.parseInt(str[0]);
                    int value = Integer.parseInt(str[1]);
                    obj.insertAtIndex(arr, index, value);
                } else if (op.equals("searchAtIndex")) {
                    int index = Integer.parseInt(br.readLine());
                    System.out.println(obj.searchAtIndex(arr, index));
                } else if (op.equals("searchValue")) {
                    int val = Integer.parseInt(br.readLine());
                    System.out.println(obj.searchValue(arr, val));
                } else {
                    System.out.println("Unknown operation. Try : insertAtEnd, insertAtIndex, searchAtIndex, " +
                            "searchValue, queryAllFromDb");
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    void queryAllFromDb(){
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite:sample.db");
             Statement statement = connection.createStatement();){
            ResultSet rs = statement.executeQuery("select count(*) as count from extended_array");
            while(rs.next())
            {
                // read the result set
                System.out.println ("value = " + rs.getString("count"));
            }
        }catch (Exception e){
            e.printStackTrace();
        }
    }

    void createTable(){
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite:sample.db");
             Statement statement = connection.createStatement();)
        {
            statement.setQueryTimeout(30);  // set timeout to 30 sec.

            statement.executeUpdate("drop table if exists extended_array");
            statement.executeUpdate("create table extended_array (id integer PRIMARY KEY AUTOINCREMENT, value integer)");
            statement.executeUpdate("INSERT INTO sqlite_sequence (name, seq) VALUES ('extended_array'," +maxInMemorySize+")");
            statement.executeUpdate("create index idx_value on extended_array(value)");
        }
        catch(SQLException e)
        {
            e.printStackTrace(System.err);
        }
    }

    public int[] createDummyArrays(int objectCount){
        int arr[] = null;
        if(objectCount > maxInMemorySize){
            arr = new int[maxInMemorySize];
            for(int i=0;i<maxInMemorySize;i++){
                arr[i] = i;
            }

            try (Connection connection = DriverManager.getConnection("jdbc:sqlite:sample.db");
                 )
            {
                connection.setAutoCommit(false);
                PreparedStatement stmt = connection.prepareStatement("insert into extended_array (value) values(?)");
                int batch = 0;
                int countBatch = 0;
                for(int i=maxInMemorySize;i<objectCount;i++){
                    stmt.setInt(1, i);
                    stmt.addBatch();
                    batch++;
                    if(batch == 100000 || i == objectCount-1){
                        int[] updateCounts = stmt.executeBatch();
                        System.out.println(updateCounts.length);
                        System.out.println("committed batch = "+(countBatch++));
                        batch = 0;
                        connection.commit();
                    }
                }

            }
            catch(SQLException e) {
                e.printStackTrace(System.err);
            }
        }
        else{
            arr = new int[objectCount];
            for(int i=0;i<objectCount;i++){
                arr[i] = i;
            }
        }
        return arr;
    }

    public void insertAtIndex(int arr[], int index, int value) throws Exception{
        if(index < arr.length){
            arr[index] = value;
        }
        else{
            if(searchDatabaseForIndex(index) != -1){
                insertIntoIndexDatabase(index, value);
            }
            else{
                System.out.println("Not a valid index to insert values into");
            }
        }
    }

    public void insertAtEnd(int val){
        insertAtEndDatabase(val);
    }

    public int searchAtIndex(int arr[], int index) throws Exception {
        if(index < arr.length){
            return arr[index];
        }
        else{
            return searchDatabaseForIndex(index);
        }
    }

    public int searchValue(int arr[] , int val) throws Exception {
        for(int i = 0;i<arr.length;i++){
            if(arr[i] == val){
                return i;
            }
        }

        return searchValueDatabase(val);
    }

    private int searchDatabaseForIndex(int index) throws Exception{
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite:sample.db");
             Statement statement = connection.createStatement();
        ){
            ResultSet rs = statement.executeQuery("select * from extended_array where id =" +index);
            if(rs.next()) {
                return rs.getInt("value");
            }
        }catch (Exception e){
            e.printStackTrace(System.err);
        }
        throw new Exception("Element not found at index");
    }

    private int searchValueDatabase(int val) throws Exception {
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite:sample.db");
             Statement statement = connection.createStatement();
        ){
            ResultSet rs = statement.executeQuery("select * from extended_array where value =" +val);
            if(rs.next()) {
                return rs.getInt("id");
            }
        }catch (Exception e){
            e.printStackTrace(System.err);
        }
        throw new Exception("Element not found exception");
    }

    private void insertIntoIndexDatabase(int id, int val){
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite:sample.db");
             Statement statement = connection.createStatement();
        ){
            statement.executeQuery("update extended_array value = "+ val +" where id =" +id);
        }catch (Exception e){
            e.printStackTrace(System.err);
        }
    }

    private void insertAtEndDatabase(int val){
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite:sample.db");
             Statement statement = connection.createStatement();
        ){
            statement.executeUpdate("insert into extended_array (value) values(" + val + ")");
        }catch (Exception e){
            e.printStackTrace(System.err);
        }
    }

}
