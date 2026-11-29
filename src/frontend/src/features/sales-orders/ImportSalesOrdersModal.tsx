import { InboxOutlined } from '@ant-design/icons'
import { Alert, Button, Modal, Table, Typography, Upload } from 'antd'
import { useState } from 'react'
import { extractErrorMessage, extractImportRowErrors, type ImportRowError } from '../../api/apiError'
import { localPagination } from '../../api/pagination'
import { DownloadTemplateButton } from '../../components/DownloadTemplateButton'
import { ImportSkippedRowsNotice } from '../../components/ImportSkippedRowsNotice'
import { clearLastSimulation } from '../dashboard/simulationStore'
import { downloadSalesOrderImportTemplate, importSalesOrdersExcel } from './salesOrdersApi'
import type { SalesOrderImportResult } from './types'

/** Khớp với spring.servlet.multipart.max-file-size của backend và client_max_body_size của nginx. */
const MAX_FILE_BYTES = 10 * 1024 * 1024

interface Props {
  open: boolean
  onClose: () => void
  onImported: () => void
}

export function ImportSalesOrdersModal({ open, onClose, onImported }: Props) {
  const [file, setFile] = useState<File | null>(null)
  const [importing, setImporting] = useState(false)
  const [result, setResult] = useState<SalesOrderImportResult | null>(null)
  const [rowErrors, setRowErrors] = useState<ImportRowError[] | null>(null)
  const [errorText, setErrorText] = useState<string | null>(null)

  function resetOutcome() {
    setResult(null)
    setRowErrors(null)
    setErrorText(null)
  }

  function handleClose() {
    setFile(null)
    resetOutcome()
    onClose()
  }

  async function handleImport() {
    if (!file) {
      return
    }
    setImporting(true)
    resetOutcome()
    try {
      const imported = await importSalesOrdersExcel(file)
      clearLastSimulation()
      setResult(imported)
      onImported()
    } catch (error) {
      const errors = extractImportRowErrors(error)
      if (errors) {
        setRowErrors(errors)
      } else {
        setErrorText(extractErrorMessage(error, 'Không nhập được file đơn hàng.'))
      }
    } finally {
      setImporting(false)
    }
  }

  return (
    <Modal
      title="Nhập đơn hàng từ file Excel"
      open={open}
      onCancel={handleClose}
      width={560}
      footer={[
        <Button key="close" onClick={handleClose}>
          Đóng
        </Button>,
        <Button key="import" type="primary" disabled={!file} loading={importing} onClick={handleImport}>
          Nhập dữ liệu
        </Button>,
      ]}
    >
      <Alert
        type="warning"
        showIcon
        style={{ marginBottom: 16 }}
        title="Chỉ nhận các dòng thuộc nhóm vật tư cửa"
        description="Các dòng khác trong file (vật tư bộ tời, motor cuốn cửa...) sẽ tự động bị bỏ qua, không tính là lỗi."
      />

      <div
        style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', gap: 12, marginBottom: 12 }}
      >
        <Typography.Text type="secondary" style={{ fontSize: 12 }}>
          Chưa có file đúng định dạng? Tải file mẫu, điền dữ liệu rồi chọn lại ở đây — nhớ xóa các dòng ví dụ tô vàng trước khi nhập.
        </Typography.Text>
        <DownloadTemplateButton download={downloadSalesOrderImportTemplate} filename="mau-nhap-don-hang.xlsx" />
      </div>

      <Upload.Dragger
        accept=".xlsx,.xls"
        maxCount={1}
        fileList={file ? [{ uid: '1', name: file.name }] : []}
        beforeUpload={(selected) => {
          const picked = selected as unknown as File
          resetOutcome()
          // Chặn tại chỗ thay vì đẩy cả file lên rồi mới nhận lỗi từ proxy/backend.
          if (picked.size > MAX_FILE_BYTES) {
            setFile(null)
            setErrorText('File vượt quá 10MB, vui lòng xuất lại file gọn hơn từ hệ thống nguồn.')
            return false
          }
          setFile(picked)
          return false
        }}
        onRemove={() => {
          setFile(null)
          resetOutcome()
        }}
      >
        <p className="ant-upload-drag-icon">
          <InboxOutlined />
        </p>
        <p>Kéo thả file vào đây hoặc bấm để chọn file</p>
        <Typography.Text type="secondary" style={{ fontSize: 12 }}>
          Định dạng .xlsx hoặc .xls, tối đa 10MB
        </Typography.Text>
      </Upload.Dragger>

      {result && (
        <Alert
          style={{ marginTop: 16 }}
          type="success"
          showIcon
          title="Nhập đơn hàng thành công"
          description={`Đã ghi nhận ${result.totalRowsImported.toLocaleString('vi-VN')} dòng đơn hàng; bỏ qua ${result.skippedNonDoorRows.toLocaleString('vi-VN')} dòng không phải cửa.`}
        />
      )}
      {result && <ImportSkippedRowsNotice skippedRows={result.skippedRows} />}

      {result && result.approvedOrderConflicts.length > 0 && (
        <>
          <Alert
            style={{ marginTop: 12 }}
            type="warning"
            showIcon
            title={`${result.approvedOrderConflicts.length.toLocaleString('vi-VN')} bộ cửa đã duyệt không bị ghi đè`}
            description="Các bộ cửa này đã thuộc một phương án cắt được duyệt nhưng file mang dữ liệu khác. Hệ thống giữ nguyên dữ liệu đã lưu; nếu số liệu mới là đúng, hãy tự quyết định có tạo bộ cửa mới để cắt lại hay không."
          />
          <Table
            style={{ marginTop: 12 }}
            size="small"
            rowKey={(row) => `${row.ycsx}-${row.item}`}
            dataSource={result.approvedOrderConflicts}
            pagination={
              result.approvedOrderConflicts.length > 10 ? localPagination((total) => `${total} bộ cửa`) : false
            }
            scroll={{ y: 240 }}
            columns={[
              { title: 'Lô sản xuất', dataIndex: 'ycsx', width: 120 },
              { title: 'Bộ cửa', dataIndex: 'item', width: 80, render: (item: number) => `#${item}` },
              { title: 'Phương án', dataIndex: 'approvedPlanId', width: 105, render: (id: number) => `#${id}` },
              {
                title: 'Trường khác so với file',
                dataIndex: 'changedFields',
                render: (fields: string[]) => fields.map((field) => <div key={field}>{field}</div>),
              },
            ]}
          />
        </>
      )}

      {errorText && <Alert style={{ marginTop: 16 }} type="error" showIcon title={errorText} />}

      {rowErrors && (
        <>
          <Alert
            style={{ marginTop: 16 }}
            type="error"
            showIcon
            title={`File có ${rowErrors.length} dòng dữ liệu không hợp lệ`}
            description="Không bản ghi nào được lưu — toàn bộ lượt nhập bị hủy nếu còn bất kỳ dòng lỗi nào. Sửa file rồi chọn lại."
          />
          <Table
            style={{ marginTop: 12 }}
            size="small"
            rowKey={(row) => `${row.rowNumber}-${row.message}`}
            dataSource={rowErrors}
            pagination={rowErrors.length > 10 ? localPagination((total) => `${total} dòng lỗi`) : false}
            scroll={{ y: 240 }}
            columns={[
              { title: 'Dòng', dataIndex: 'rowNumber', width: 80 },
              { title: 'Lỗi', dataIndex: 'message' },
            ]}
          />
        </>
      )}
    </Modal>
  )
}
