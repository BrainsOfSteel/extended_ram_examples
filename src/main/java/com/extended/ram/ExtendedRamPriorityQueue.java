package com.extended.ram;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.*;
import java.sql.ResultSet;

public class ExtendedRamPriorityQueue {

    static class Student{
        String firstName;
        String lastName;
        int age;
        Student(String f, String l, int a){
            firstName = f;
            lastName = l;
            age = a;
        }

        @Override
        public String toString() {
            return "{" +
                    "fName='" + firstName + '\'' +
                    ", lName='" + lastName + '\'' +
                    ", age=" + age +
                    '}';
        }
    }
    
    int maxInMemorySize = 2;
    
    public static void main(String[] args) throws IOException {
        PriorityQueue<Student> pq2 = new PriorityQueue<>((o1, o2) -> {
            if(o1.firstName.compareTo(o2.firstName) == 0){
                if(o1.lastName.compareTo(o2.lastName) == 0){
                    return Integer.compare(o1.age, o2.age);
                }
                else{
                    return o1.lastName.compareTo(o2.lastName);
                }
            }
            else{
                return o1.firstName.compareTo(o2.firstName);
            }
        });

        PriorityQueue<Student> pq = new PriorityQueue<>((o1, o2) -> {
            if(o1.firstName.compareTo(o2.firstName) == 0){
                if(o1.lastName.compareTo(o2.lastName) == 0){
                    return Integer.compare(o1.age, o2.age);
                }
                else{
                    return o1.lastName.compareTo(o2.lastName);
                }
            }
            else{
                return o1.firstName.compareTo(o2.firstName);
            }
        });
        ExtendedRamPriorityQueue pqExtended = new ExtendedRamPriorityQueue();
        pqExtended.createTable();
        BufferedReader br = new BufferedReader(new InputStreamReader(System.in));
        pqExtended.addDummyData(pq, pq2);
        System.out.println("created dummy data");
        while(true){
            String input = br.readLine();
            if(input.equals("add")){
                String[] str = br.readLine().split(" ");
                pqExtended.add(pq, pq2, new Student(str[0], str[1], Integer.parseInt(str[2])));
            }
            else if(input.equals("peek")){
                System.out.println(pqExtended.peek(pq));
            }
            else if(input.equals("poll")){
                System.out.println(pqExtended.poll(pq));
            }
            else if(input.equals("topNElement")){
                int n = Integer.parseInt(br.readLine());
                pqExtended.topNElement(pq, pq2, n);
            }
            else if(input.equals("queryFromAllDb")){
                pqExtended.queryAllFromDb();
            }
            else{
                System.out.println("Unknown operation. Try : peek, poll, queryAllFromDb, topNElement");
            }
        }
        
    }

    void addDummyData(PriorityQueue<Student> pq, PriorityQueue<Student> pq2){
        for(int i =0;i<maxInMemorySize + 1000;i++){
            String fName = "firstName "+i;
            String lName = "lastName "+i;
            int age = 10;
            Student s = new Student(fName, lName, age);
            add(pq, pq2, s);
        }
    }

    void createTable(){
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite:sample.db");
             Statement statement = connection.createStatement();)
        {
            statement.setQueryTimeout(30);  // set timeout to 30 sec.

            statement.executeUpdate("drop table if exists extended_pq");
            statement.executeUpdate("create table extended_pq (id integer PRIMARY KEY AUTOINCREMENT, " +
                    "firstName varchar(100) not null, lastName varchar(100) not null, age integer not null)");
            statement.executeUpdate("INSERT INTO sqlite_sequence (name, seq) VALUES ('extended_pq'," +maxInMemorySize+")");
            statement.executeUpdate("create index idx_fname_lname_age on extended_pq(firstName, lastName, age)");
        }
        catch(SQLException e)
        {
            e.printStackTrace(System.err);
        }
    }

    Student poll(PriorityQueue<Student> pq){
        if(!pq.isEmpty()){
            return pq.poll();
        }
        else{
            return pollFromDatabase();
        }
    }

    Student peek(PriorityQueue<Student> pq){
        if(!pq.isEmpty()){
            return pq.peek();
        }
        else{
            return peekFromDatabase();
        }
    }
    
    void add(PriorityQueue<Student> pq, PriorityQueue<Student> pq2, Student s){
        if(pq.size() == maxInMemorySize){
            pq.add(s);
            int size = pq.size();
            while(size > 1){
                pq2.add(pq.poll());
                size--;
            }
            Student newStudent = pq.poll();
            size = pq2.size();
            while(size > 0){
                pq.add(pq2.poll());
                size--;
            }
            addToDatabase(newStudent);
        }
        else{
            addToDatabase(s);
            Student fromDb = pollFromDatabase();
            pq.add(fromDb);
        }
    }

    void addToDatabase(Student s){
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite:sample.db");
             )
        {
            String sql = "INSERT INTO extended_pq (firstName, lastName, age) VALUES (?, ?, ?)";
            PreparedStatement pstmt = connection.prepareStatement(sql);
            pstmt.setString(1, s.firstName);
            pstmt.setString(2, s.lastName);
            pstmt.setInt(3, s.age);
            pstmt.executeUpdate();
        }catch (Exception e){
            e.printStackTrace(System.err);
        }
    }

    Student pollFromDatabase(){
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite:sample.db");
             Statement statement = connection.createStatement();)
        {
            System.out.println("Polling from db");
            ResultSet rs = statement.executeQuery("select * from extended_pq order by firstName, lastName, age limit 1");
            if(rs.next()){
                String firstName = rs.getString("firstName");
                String lastName = rs.getString("lastName");
                int age = rs.getInt("age");
                int id = rs.getInt("id");
                statement.executeUpdate("delete from extended_pq where id = "+id);
                return new Student(firstName, lastName, age);
            }
        }catch (Exception e){
            e.printStackTrace(System.err);
        }
        return null;
    }

    Student peekFromDatabase(){
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite:sample.db");
             Statement statement = connection.createStatement();)
        {
            System.out.println("Peeking from Db");
            ResultSet rs = statement.executeQuery("select * from extended_pq order by firstName, lastName, age limit 1");
            if(rs.next()){
                String firstName = rs.getString("firstName");
                String lastName = rs.getString("lastName");
                int age = rs.getInt("age");
                return new Student(firstName, lastName, age);
            }
        }catch (Exception e){
            e.printStackTrace(System.err);
        }
        return null;
    }

    void topNElement(PriorityQueue<Student> pq, PriorityQueue<Student> pq2, int n){
        while(n > 0 && !pq.isEmpty()){
            Student s = pq.poll();
            System.out.println(s);
            pq2.add(s);
            n--;
        }

        while(!pq2.isEmpty()){
            pq.add(pq2.poll());
        }

        System.out.println("Getting n from database = "  + n);
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite:sample.db");
             Statement statement = connection.createStatement();)
        {
            ResultSet rs = statement.executeQuery("select * from extended_pq order by firstName, lastName, age limit "+n);
            while(rs.next()){
                String firstName = rs.getString("firstName");
                String lastName = rs.getString("lastName");
                int age = rs.getInt("age");
                Student s = new Student(firstName, lastName, age);
                System.out.println(s);
            }
        }catch (Exception e){
            e.printStackTrace(System.err);
        }
    }

    void queryAllFromDb(){
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite:sample.db");
             Statement statement = connection.createStatement();){
            ResultSet rs = statement.executeQuery("select * from extended_pq");
            while(rs.next())
            {
                System.out.println("firstname = " + rs.getString("firstName")
                        +" lastName = "+rs.getString("lastName") + " age = "+rs.getInt("age")
                + " id = "+rs.getInt("id"));
            }
        }catch (Exception e){
            e.printStackTrace();
        }
    }
}
