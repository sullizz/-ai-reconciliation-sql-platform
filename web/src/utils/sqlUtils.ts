// SQL语法高亮工具
export const highlightSQL = (sql: string): string => {
  if (!sql) return '';

  const keywords = [
    'SELECT', 'FROM', 'WHERE', 'JOIN', 'LEFT', 'RIGHT', 'INNER', 'OUTER', 'ON',
    'AND', 'OR', 'NOT', 'IN', 'LIKE', 'BETWEEN', 'IS', 'NULL',
    'ORDER', 'BY', 'GROUP', 'HAVING', 'LIMIT', 'OFFSET',
    'INSERT', 'INTO', 'VALUES', 'UPDATE', 'SET', 'DELETE',
    'CREATE', 'TABLE', 'DROP', 'ALTER', 'TRUNCATE',
    'UNION', 'ALL', 'DISTINCT', 'AS', 'CASE', 'WHEN', 'THEN', 'ELSE', 'END',
    'COUNT', 'SUM', 'AVG', 'MIN', 'MAX', 'ABS', 'COALESCE',
    'ASC', 'DESC', 'WITH', 'ROW', 'ROWS',
  ];

  const functions = [
    'COUNT', 'SUM', 'AVG', 'MIN', 'MAX', 'ABS', 'COALESCE', 'NULLIF',
    'CAST', 'CONVERT', 'DATE_DIFF', 'SUBSTRING', 'CONCAT', 'LENGTH',
  ];

  let result = sql;

  // 高亮注释
  result = result.replace(/(--[^\n]*)/g, '<span class="sql-comment">$1</span>');
  result = result.replace(/(\/\*[\s\S]*?\*\/)/g, '<span class="sql-comment">$1</span>');

  // 高亮字符串
  result = result.replace(/('([^']*)')/g, '<span class="sql-string">$1</span>');

  // 高亮数字
  result = result.replace(/\b(\d+\.?\d*)\b/g, '<span class="sql-number">$1</span>');

  // 高亮函数
  functions.forEach((func) => {
    const regex = new RegExp(`\\b(${func})\\b`, 'gi');
    result = result.replace(regex, '<span class="sql-function">$1</span>');
  });

  // 高亮关键字
  keywords.forEach((keyword) => {
    const regex = new RegExp(`\\b(${keyword})\\b`, 'gi');
    result = result.replace(regex, '<span class="sql-keyword">$1</span>');
  });

  return result;
};

// 复制到剪贴板
export const copyToClipboard = (text: string): Promise<void> => {
  return navigator.clipboard.writeText(text);
};

// 格式化SQL（简单版）
export const formatSQL = (sql: string): string => {
  if (!sql) return '';

  let result = sql;
  const keywords = ['SELECT', 'FROM', 'WHERE', 'JOIN', 'LEFT JOIN', 'RIGHT JOIN', 'INNER JOIN', 'ORDER BY', 'GROUP BY'];

  keywords.forEach((keyword) => {
    const regex = new RegExp(`\\b${keyword}\\b`, 'gi');
    result = result.replace(regex, '\n' + keyword);
  });

  // 清理多余换行
  result = result.replace(/\n\s*\n/g, '\n');

  return result.trim();
};

// 获取时间范围描述
export const getTimeRangeDesc = (days: number): string => {
  if (days === 1) return '今天';
  if (days === 7) return '最近7天';
  if (days === 30) return '最近30天';
  return `最近${days}天`;
};

// 解析DDL字段类型
export const parseFieldType = (type: string): { category: string; info: string } => {
  const upperType = type.toUpperCase();

  if (upperType.includes('INT') || upperType.includes('BIGINT') || upperType.includes('SMALLINT')) {
    return { category: 'number', info: '整数' };
  }
  if (upperType.includes('DECIMAL') || upperType.includes('FLOAT') || upperType.includes('DOUBLE')) {
    return { category: 'number', info: '小数' };
  }
  if (upperType.includes('CHAR') || upperType.includes('VARCHAR') || upperType.includes('TEXT')) {
    return { category: 'string', info: '字符串' };
  }
  if (upperType.includes('DATE') || upperType.includes('TIME')) {
    return { category: 'date', info: '日期时间' };
  }
  if (upperType.includes('BOOLEAN')) {
    return { category: 'boolean', info: '布尔' };
  }

  return { category: 'other', info: '其他' };
};
