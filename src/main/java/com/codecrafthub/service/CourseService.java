package com.codecrafthub.service;

import com.codecrafthub.model.Course;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.locks.ReentrantReadWriteLock;

@Service
public class CourseService {

    private static final String DATA_FILE = "courses.json";
    private final ObjectMapper objectMapper;
    private final ReentrantReadWriteLock lock = new ReentrantReadWriteLock();

    public CourseService(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public List<Course> loadCourses() throws IOException {
        lock.readLock().lock();
        try {
            File file = new File(DATA_FILE);
            if (!file.exists()) {
                return new ArrayList<>();
            }
            return objectMapper.readValue(file, new TypeReference<List<Course>>() {});
        } finally {
            lock.readLock().unlock();
        }
    }

    public void saveCourses(List<Course> courses) throws IOException {
        lock.writeLock().lock();
        try {
            File file = new File(DATA_FILE);
            if (!file.getParentFile().exists()) {
                file.getParentFile().mkdirs();
            }
            if (!file.exists()) {
                file.createNewFile();
            }
            objectMapper.writerWithDefaultPrettyPrinter().writeValue(file, courses);
        } finally {
            lock.writeLock().unlock();
        }
    }

    public Course addCourse(Course course) throws IOException {
        lock.writeLock().lock();
        try {
            List<Course> courses = new ArrayList<>();
            File file = new File(DATA_FILE);
            if (file.exists()) {
                courses = objectMapper.readValue(file, new TypeReference<List<Course>>() {});
            }
            int nextId = courses.stream()
                    .mapToInt(Course::getId)
                    .max()
                    .orElse(0) + 1;
            course.setId(nextId);
            course.setCreatedAt(java.time.LocalDateTime.now());
            courses.add(course);
            saveCoursesUnsafe(courses);
            return course;
        } finally {
            lock.writeLock().unlock();
        }
    }

    public Course getCourseById(Integer id) throws IOException {
        List<Course> courses = loadCourses();
        return courses.stream()
                .filter(c -> c.getId().equals(id))
                .findFirst()
                .orElse(null);
    }

    public Course updateCourse(Integer id, Course updatedCourse) throws IOException {
        lock.writeLock().lock();
        try {
            List<Course> courses = new ArrayList<>();
            File file = new File(DATA_FILE);
            if (file.exists()) {
                courses = objectMapper.readValue(file, new TypeReference<List<Course>>() {});
            }
            for (int i = 0; i < courses.size(); i++) {
                if (courses.get(i).getId().equals(id)) {
                    Course existing = courses.get(i);
                    if (updatedCourse.getName() != null) existing.setName(updatedCourse.getName());
                    if (updatedCourse.getDescription() != null) existing.setDescription(updatedCourse.getDescription());
                    if (updatedCourse.getTargetDate() != null) existing.setTargetDate(updatedCourse.getTargetDate());
                    if (updatedCourse.getStatus() != null) existing.setStatus(updatedCourse.getStatus());
                    courses.set(i, existing);
                    saveCoursesUnsafe(courses);
                    return existing;
                }
            }
            return null;
        } finally {
            lock.writeLock().unlock();
        }
    }

    public void deleteCourse(Integer id) throws IOException {
        lock.writeLock().lock();
        try {
            List<Course> courses = new ArrayList<>();
            File file = new File(DATA_FILE);
            if (file.exists()) {
                courses = objectMapper.readValue(file, new TypeReference<List<Course>>() {});
            }
            boolean removed = courses.removeIf(c -> c.getId().equals(id));
            if (removed) {
                saveCoursesUnsafe(courses);
            }
        } finally {
            lock.writeLock().unlock();
        }
    }

    private void saveCoursesUnsafe(List<Course> courses) throws IOException {
        File file = new File(DATA_FILE);
        if (!file.getParentFile().exists()) {
            file.getParentFile().mkdirs();
        }
        if (!file.exists()) {
            file.createNewFile();
        }
        objectMapper.writerWithDefaultPrettyPrinter().writeValue(file, courses);
    }
}