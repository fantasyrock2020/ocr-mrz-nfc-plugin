import AVFoundation
import UIKit
import Vision

final class MrzScannerViewController: UIViewController, AVCaptureVideoDataOutputSampleBufferDelegate {
    private let session = AVCaptureSession()
    private let previewLayer = AVCaptureVideoPreviewLayer()
    private let closeButton = UIButton(type: .system)
    private let titleLabel = UILabel()
    private let frameView = UIView()
    private let output = AVCaptureVideoDataOutput()
    private let scanQueue = DispatchQueue(label: "mrz.scan.queue")
    private var processing = false
    private var hasCompleted = false
    private let completion: ([String?: Any?]?) -> Void

    init(title: String, completion: @escaping ([String?: Any?]?) -> Void) {
        self.completion = completion
        super.init(nibName: nil, bundle: nil)
        modalPresentationStyle = .fullScreen
        titleLabel.text = title
    }

    required init?(coder: NSCoder) {
        fatalError("init(coder:) has not been implemented")
    }

    override func viewDidLoad() {
        super.viewDidLoad()
        view.backgroundColor = .black
        configurePreview()
        configureOverlay()
        configureSession()
    }

    override func viewWillDisappear(_ animated: Bool) {
        super.viewWillDisappear(animated)
        if session.isRunning { session.stopRunning() }
    }

    private func configurePreview() {
        previewLayer.session = session
        previewLayer.videoGravity = .resizeAspectFill
        previewLayer.frame = view.bounds
        view.layer.addSublayer(previewLayer)
    }

    private func configureOverlay() {
        titleLabel.textColor = .white
        titleLabel.textAlignment = .center
        titleLabel.font = .systemFont(ofSize: 16, weight: .semibold)
        titleLabel.numberOfLines = 2
        titleLabel.translatesAutoresizingMaskIntoConstraints = false
        view.addSubview(titleLabel)

        closeButton.setTitle("Dong", for: .normal)
        closeButton.setTitleColor(.white, for: .normal)
        closeButton.titleLabel?.font = .systemFont(ofSize: 16, weight: .semibold)
        closeButton.translatesAutoresizingMaskIntoConstraints = false
        closeButton.addTarget(self, action: #selector(closeScanner), for: .touchUpInside)
        view.addSubview(closeButton)

        frameView.layer.borderColor = UIColor.systemYellow.cgColor
        frameView.layer.borderWidth = 2
        frameView.layer.cornerRadius = 8
        frameView.backgroundColor = .clear
        frameView.translatesAutoresizingMaskIntoConstraints = false
        view.addSubview(frameView)

        NSLayoutConstraint.activate([
            closeButton.topAnchor.constraint(equalTo: view.safeAreaLayoutGuide.topAnchor, constant: 12),
            closeButton.leadingAnchor.constraint(equalTo: view.leadingAnchor, constant: 20),
            titleLabel.topAnchor.constraint(equalTo: view.safeAreaLayoutGuide.topAnchor, constant: 12),
            titleLabel.leadingAnchor.constraint(equalTo: view.leadingAnchor, constant: 72),
            titleLabel.trailingAnchor.constraint(equalTo: view.trailingAnchor, constant: -72),
            frameView.leadingAnchor.constraint(equalTo: view.leadingAnchor, constant: 24),
            frameView.trailingAnchor.constraint(equalTo: view.trailingAnchor, constant: -24),
            frameView.centerYAnchor.constraint(equalTo: view.centerYAnchor),
            frameView.heightAnchor.constraint(equalToConstant: 150)
        ])
    }

    override func viewDidLayoutSubviews() {
        super.viewDidLayoutSubviews()
        previewLayer.frame = view.bounds
    }

    private func configureSession() {
        switch AVCaptureDevice.authorizationStatus(for: .video) {
        case .authorized:
            startSession()
        case .notDetermined:
            AVCaptureDevice.requestAccess(for: .video) { [weak self] granted in
                DispatchQueue.main.async { granted ? self?.startSession() : self?.closeScanner() }
            }
        default:
            closeScanner()
        }
    }

    private func startSession() {
        guard !session.isRunning else { return }
        session.beginConfiguration()
        session.sessionPreset = .hd1280x720

        guard let device = AVCaptureDevice.default(.builtInWideAngleCamera, for: .video, position: .back),
              let input = try? AVCaptureDeviceInput(device: device),
              session.canAddInput(input) else {
            session.commitConfiguration()
            closeScanner()
            return
        }
        session.addInput(input)

        output.alwaysDiscardsLateVideoFrames = true
        output.setSampleBufferDelegate(self, queue: scanQueue)
        if session.canAddOutput(output) { session.addOutput(output) }

        if let connection = output.connection(with: .video), connection.isVideoOrientationSupported {
            connection.videoOrientation = .portrait
        }
        session.commitConfiguration()
        session.startRunning()
    }

    @objc private func closeScanner() {
        guard !hasCompleted else { return }
        hasCompleted = true
        session.stopRunning()
        dismiss(animated: true) { [completion] in completion(nil) }
    }

    func closeScannerManually() {
        closeScanner()
    }

    func captureOutput(_ output: AVCaptureOutput, didOutput sampleBuffer: CMSampleBuffer, from connection: AVCaptureConnection) {
        guard !processing, !hasCompleted else { return }
        processing = true
        guard let pixelBuffer = CMSampleBufferGetImageBuffer(sampleBuffer) else {
            processing = false
            return
        }

        let request = VNRecognizeTextRequest { [weak self] request, error in
            defer { self?.processing = false }
            guard error == nil,
                  let observations = request.results as? [VNRecognizedTextObservation] else { return }

            let lines = observations.compactMap { observation -> String? in
                guard let candidate = observation.topCandidates(1).first else { return nil }
                let normalized = candidate.string
                    .uppercased()
                    .replacingOccurrences(of: " ", with: "")
                    .replacingOccurrences(of: "\t", with: "")
                return normalized
            }.filter { $0.count == 30 || $0.count == 36 || $0.count == 44 }

            guard let mrz = MrzParser.extract(from: lines) else { return }
            DispatchQueue.main.async { [weak self] in
                guard let self, !self.hasCompleted else { return }
                self.hasCompleted = true
                self.session.stopRunning()
                self.dismiss(animated: true) { [completion = self.completion] in
                    completion(mrz)
                }
            }
        }
        request.recognitionLevel = .accurate
        request.usesLanguageCorrection = false

        let handler = VNImageRequestHandler(cvPixelBuffer: pixelBuffer, orientation: .right, options: [:])
        try? handler.perform([request])
    }
}

enum MrzParser {
    static func extract(from lines: [String]) -> [String?: Any?]? {
        for line in lines {
            let td1Lines = lines.filter { $0.count == 30 }
            if td1Lines.count >= 3 {
                let candidate = Array(td1Lines.prefix(3))
                return parse(candidate)
            }
            let td2Lines = lines.filter { $0.count == 36 }
            if td2Lines.count >= 2 {
                let candidate = Array(td2Lines.prefix(2))
                return parse(candidate)
            }
            let td3Lines = lines.filter { $0.count == 44 }
            if td3Lines.count >= 2 {
                let candidate = Array(td3Lines.prefix(2))
                return parse(candidate)
            }
        }
        return nil
    }

    private static func parse(_ lines: [String]) -> [String?: Any?]? {
        guard lines.count == 1 || lines.count == 2 || lines.count == 3 else { return nil }
        let raw = lines.joined(separator: "\n")

        if lines.count == 2, lines[0].count == 44, lines[1].count == 44 {
            let first = lines[0], second = lines[1]
            return baseMap(
                documentType: String(first.prefix(2)), countryCode: String(first.dropFirst(2).prefix(3)),
                surname: String(second.prefix(0)), givenNames: "", documentNumber: String(first.dropFirst(5).prefix(9)),
                documentNumberCheckDigit: char(first, at: 14), nationality: String(first.dropFirst(10).prefix(3)),
                birthDate: String(second.prefix(6)), birthDateCheckDigit: char(second, at: 6), sex: char(second, at: 7),
                expiryDate: String(second.dropFirst(8).prefix(6)), expiryDateCheckDigit: char(second, at: 14),
                optionalData: String(second.dropFirst(15).prefix(14)), compositeCheckDigit: char(second, at: 43),
                format: "TD3", rawMrz: raw
            )
        }

        if lines.count == 2, lines[0].count == 36, lines[1].count == 36 {
            let first = lines[0], second = lines[1]
            return baseMap(
                documentType: String(first.prefix(2)), countryCode: String(first.dropFirst(2).prefix(3)),
                surname: String(second.prefix(0)), givenNames: "", documentNumber: String(first.dropFirst(5).prefix(9)),
                documentNumberCheckDigit: char(first, at: 14), nationality: String(first.dropFirst(10).prefix(3)),
                birthDate: String(second.prefix(6)), birthDateCheckDigit: char(second, at: 6), sex: char(second, at: 7),
                expiryDate: String(second.dropFirst(8).prefix(6)), expiryDateCheckDigit: char(second, at: 14),
                optionalData: String(second.dropFirst(15).prefix(11)), compositeCheckDigit: char(second, at: 35),
                format: "TD2", rawMrz: raw
            )
        }

        if lines.count == 3, lines.allSatisfy({ $0.count == 30 }) {
            let first = lines[0], second = lines[1]
            return baseMap(
                documentType: String(first.prefix(2)), countryCode: String(first.dropFirst(2).prefix(3)),
                surname: "", givenNames: "", documentNumber: String(first.dropFirst(5).prefix(9)),
                documentNumberCheckDigit: char(first, at: 14), nationality: String(second.dropFirst(10).prefix(3)),
                birthDate: String(second.prefix(6)), birthDateCheckDigit: char(second, at: 6), sex: char(second, at: 7),
                expiryDate: String(second.dropFirst(8).prefix(6)), expiryDateCheckDigit: char(second, at: 14),
                optionalData: String(second.dropFirst(15).prefix(15)), compositeCheckDigit: char(second, at: 29),
                format: "TD1", rawMrz: raw
            )
        }
        return nil
    }

    private static func char(_ text: String, at index: Int) -> String {
        guard index >= 0, index < text.count else { return "" }
        return String(text[text.index(text.startIndex, offsetBy: index)])
    }

    private static func baseMap(documentType: String, countryCode: String, surname: String, givenNames: String,
                                documentNumber: String, documentNumberCheckDigit: String, nationality: String,
                                birthDate: String, birthDateCheckDigit: String, sex: String,
                                expiryDate: String, expiryDateCheckDigit: String, optionalData: String,
                                compositeCheckDigit: String, format: String, rawMrz: String) -> [String?: Any?] {
        return [
            "documentType": documentType, "countryCode": countryCode, "surname": surname,
            "givenNames": givenNames, "documentNumber": documentNumber,
            "documentNumberCheckDigit": documentNumberCheckDigit, "nationality": nationality,
            "birthDate": birthDate, "birthDateCheckDigit": birthDateCheckDigit, "sex": sex,
            "expiryDate": expiryDate, "expiryDateCheckDigit": expiryDateCheckDigit,
            "optionalData": optionalData, "compositeCheckDigit": compositeCheckDigit,
            "format": format, "rawMrz": rawMrz, "isValid": true
        ]
    }
}
