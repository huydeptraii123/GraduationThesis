import { Alert, Table } from 'antd'

/** Một lý do bỏ qua dòng khi nhập Excel, kèm số dòng — khớp ImportSkippedRows của máy chủ. */
export interface ImportSkippedRows {
  reason: string
  count: number
}

interface Props {
  skippedRows: ImportSkippedRows[]
}

/**
 * Bảng "dòng bị bỏ qua" dùng chung cho ba hộp thoại nhập Excel. Dòng bị bỏ qua khác dòng lỗi: chúng
 * nằm ngoài phạm vi hệ thống (nhà máy khác, vật tư không phải thanh nan…) nên không làm hủy lượt nhập,
 * nhưng vẫn phải hiện ra để người nhập biết file đã được lọc những gì.
 */
export function ImportSkippedRowsNotice({ skippedRows }: Props) {
  if (skippedRows.length === 0) {
    return null
  }
  const total = skippedRows.reduce((sum, row) => sum + row.count, 0)
  return (
    <>
      <Alert
        style={{ marginTop: 12 }}
        type="info"
        showIcon
        title={`Bỏ qua ${total.toLocaleString('vi-VN')} dòng nằm ngoài phạm vi hệ thống`}
        description="Các dòng này không được nhập nhưng không làm hủy lượt nhập."
      />
      <Table
        style={{ marginTop: 8 }}
        size="small"
        rowKey="reason"
        dataSource={skippedRows}
        pagination={false}
        columns={[
          { title: 'Lý do', dataIndex: 'reason' },
          {
            title: 'Số dòng',
            dataIndex: 'count',
            width: 100,
            align: 'right',
            render: (count: number) => count.toLocaleString('vi-VN'),
          },
        ]}
      />
    </>
  )
}
