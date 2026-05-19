// AI 对话记录数据仓库接口：提供 AI 对话记录实体的数据库查询方法，支持按匹配结果ID查询对话轮次
package org.example.atoa.repository;

// 导入 AI 对话记录实体类，映射数据库中的 ai_conversation 表
import org.example.atoa.model.entity.AiConversation;
// 导入 Spring Data JPA 的基础仓库接口，自动提供 CRUD 操作
import org.springframework.data.jpa.repository.JpaRepository;

// 导入 List 集合类，用于返回对话记录列表
import java.util.List;

// AI 对话记录数据仓库接口，继承 JpaRepository 自动获得基础的 CRUD 操作，主键类型为 Long
public interface AiConversationRepository extends JpaRepository<AiConversation, Long> {

    // 根据匹配结果ID查询所有对话记录，按轮次编号升序排列（保证对话顺序正确）
    // Spring Data JPA 根据方法名自动生成 SQL：SELECT * FROM ai_conversation WHERE match_id = ? ORDER BY round ASC
    // matchResultId 匹配结果ID，用于筛选指定匹配过程中的对话记录
    // 返回该匹配结果的所有对话记录列表，按轮次升序排列
    List<AiConversation> findByMatchResultIdOrderByRoundAsc(Long matchResultId);

    // 根据匹配结果ID查询所有对话记录（不排序，返回数据库默认顺序）
    // Spring Data JPA 根据方法名自动生成 SQL：SELECT * FROM ai_conversation WHERE match_id = ?
    // matchResultId 匹配结果ID，用于筛选指定匹配过程中的对话记录
    // 返回该匹配结果的所有对话记录列表
    List<AiConversation> findByMatchResultId(Long matchResultId);
}
