package com.stream.stream.info.dto;

import com.stream.stream.info.model.Department;
import lombok.Data;

import java.util.List;

@Data
public class InfoData {

    private int id;
    private String name;
    private int age;
    private Department department;

    public InfoData(int id, String name, int age, Department department){
        this.id = id;
        this.name = name;
        this.age = age;
        this.department = department;
    }
    public static List<InfoData> getSampleData() {
        return List.of(
                new InfoData(1, "Alice", 30, Department.HR),
                new InfoData(2, "Bob", 25, Department.IT),
                new InfoData(3, "Charlie", 28, Department.SALES),
                new InfoData(4, "David", 35, Department.IT),
                new InfoData(5, "Eve", 32, Department.HR),
                new InfoData(6, "Frank", 29, Department.SALES),
                new InfoData(7, "Grace", 31, Department.IT),
                new InfoData(8, "Hannah", 27, Department.HR),
                new InfoData(9, "Ian", 33, Department.SALES),
                new InfoData(10, "Jack", 26, Department.IT),
                new InfoData(11, "Karen", 34, Department.HR),
                new InfoData(12, "Leo", 30, Department.SALES),
                new InfoData(13, "Mia", 28, Department.IT),
                new InfoData(14, "Nina", 32, Department.HR),
                new InfoData(15, "Oscar", 29, Department.SALES),
                new InfoData(16, "Paul", 31, Department.IT),
                new InfoData(17, "Quinn", 27, Department.HR),
                new InfoData(18, "Rachel", 33, Department.SALES),
                new InfoData(19, "Sam", 26, Department.IT),
                new InfoData(20, "Tina", 34, Department.HR)
        );
    }
}
