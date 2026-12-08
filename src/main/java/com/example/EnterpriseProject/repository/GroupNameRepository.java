package com.example.EnterpriseProject.repository;

import com.example.EnterpriseProject.entity.GroupName;
import com.example.EnterpriseProject.entity.LineName;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface GroupNameRepository extends JpaRepository<GroupName, Integer> {

    List<GroupName> findByLine_Id(Integer lineId);

    List<GroupName> findByLine(LineName line);

    List<GroupName> findByGroupName(String groupName);
}

