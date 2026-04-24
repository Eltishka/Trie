import org.example.application.dto.request.RegisterRequest
import org.example.application.dto.response.RegisterResponse
import org.example.application.dto.response.ResponseStatus
import org.example.application.service.DeserializationService
import org.example.application.service.MachineService
import org.example.application.service.requestprocesser.RequestProcesserUtils
import org.example.application.service.requestprocesser.impl.RegisterServiceImpl
import org.example.domain.TrieNode
import org.example.domain.TrieNode.Companion.MAX_LEVEL
import org.example.domain.service.TrieNodeService
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.mockito.InjectMocks
import org.mockito.Mock
import org.mockito.junit.jupiter.MockitoExtension
import org.mockito.kotlin.*
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

@ExtendWith(MockitoExtension::class)
class RegisterServiceImplTest {

    @Mock
    private lateinit var trieNodeService: TrieNodeService

    @Mock
    private lateinit var requestProcesserUtils: RequestProcesserUtils

    @Mock
    private lateinit var machineService: MachineService

    @Mock
    private lateinit var deserializationService: DeserializationService

    @InjectMocks
    private lateinit var registerService: RegisterServiceImpl

    private lateinit var registerRequest: RegisterRequest
    private val testDomain = "12345678"
    private val testLevel = 3
    private val testAddress = "192.168.1.1:8080"
    private val testTimestamp = System.currentTimeMillis()

    @BeforeEach
    fun setUp() {
        registerRequest = RegisterRequest(
            domain = testDomain,
            level = testLevel,
            address = testAddress,
            requestBeforeDeserialization = ""
        )
    }

    @Test
    fun `process should delegate to register with RegisterRequest`() {
        // Given
        val expectedResponse = RegisterResponse(ResponseStatus.SUCCESS)

        val spyService = spy(registerService)
        doReturn(expectedResponse).whenever(spyService).register(registerRequest)

        // When
        val result = spyService.process(registerRequest)

        // Then
        assertEquals(expectedResponse, result)
        verify(spyService, times(1)).register(registerRequest)
    }

    @Test
    fun `register should return success response when registration at max level succeeds`() {
        // Given
        val expectedResponse = RegisterResponse(ResponseStatus.SUCCESS)

        doAnswer { invocation ->
            val onMaxLevelOwn = invocation.getArgument<() -> RegisterResponse>(3)
            onMaxLevelOwn.invoke()
        }.whenever(requestProcesserUtils).iterateOverLevels(
            eq(testDomain),
            eq(testLevel),
            any(),
            any(),
            any(),
            any(),
            any()
        )

        val parentPrefix = testDomain.dropLast(1)
        val lastChar = testDomain.last()
        whenever(deserializationService.getTimestamp(registerRequest)).thenReturn(testTimestamp)
        whenever(trieNodeService.createNewChild(parentPrefix, lastChar, listOf(testAddress), testTimestamp))
            .thenReturn(true)

        val prefix = testDomain.take(testLevel)
        whenever(trieNodeService.getTrieNode(prefix)).thenReturn(null)

        // When
        val result = registerService.register(registerRequest)

        // Then
        assertEquals(ResponseStatus.SUCCESS, result.status)
        verify(trieNodeService).createNewChild(parentPrefix, lastChar, listOf(testAddress), testTimestamp)
    }

    @Test
    fun `register should return already taken response when endpoint already exists`() {
        // Given
        doAnswer { invocation ->
            val onMaxLevelOwn = invocation.getArgument<() -> RegisterResponse>(3)
            onMaxLevelOwn.invoke()
        }.whenever(requestProcesserUtils).iterateOverLevels(
            eq(testDomain),
            eq(testLevel),
            any(),
            any(),
            any(),
            any(),
            any()
        )

        val parentPrefix = testDomain.dropLast(1)
        val lastChar = testDomain.last()
        whenever(deserializationService.getTimestamp(registerRequest)).thenReturn(testTimestamp)
        whenever(trieNodeService.createNewChild(parentPrefix, lastChar, listOf(testAddress), testTimestamp))
            .thenReturn(false)

        val prefix = testDomain.take(testLevel)
        whenever(trieNodeService.getTrieNode(prefix)).thenReturn(null)

        // When
        val result = registerService.register(registerRequest)

        // Then
        assertEquals(ResponseStatus.ALREADY_TAKEN, result.status)
    }

    @Test
    fun `register should add replica when replication is necessary`() {
        // Given
        doAnswer { invocation ->
            val onMaxLevelOwn = invocation.getArgument<() -> RegisterResponse>(3)
            onMaxLevelOwn.invoke()
        }.whenever(requestProcesserUtils).iterateOverLevels(
            eq(testDomain),
            eq(testLevel),
            any(),
            any(),
            any(),
            any(),
            any()
        )

        val parentPrefix = testDomain.dropLast(1)
        val lastChar = testDomain.last()
        whenever(deserializationService.getTimestamp(registerRequest)).thenReturn(testTimestamp)
        whenever(trieNodeService.createNewChild(parentPrefix, lastChar, listOf(testAddress), testTimestamp))
            .thenReturn(true)

        val prefix = testDomain.take(testLevel)
        val trieNode = mock<TrieNode>()
        whenever(trieNodeService.getTrieNode(prefix)).thenReturn(trieNode)
        whenever(trieNodeService.isReplicationNecessary(trieNode)).thenReturn(true)

        // When
        val result = registerService.register(registerRequest)

        // Then
        assertEquals(ResponseStatus.SUCCESS, result.status)
        verify(trieNodeService).addReplica(prefix, testAddress)
        assertNotNull(result.trieNodes)
        assertEquals(1, result.trieNodes.size)
    }

    @Test
    fun `register should handle branch creation when not at max level`() {
        // Given
        val branchLevel = 2
        val machineAddress = "192.168.1.100:8080"

        doAnswer { invocation ->
            val returnOnNotExistingChild = invocation.getArgument<(level: Int) -> RegisterResponse>(4)
            returnOnNotExistingChild.invoke(branchLevel)
        }.whenever(requestProcesserUtils).iterateOverLevels(
            eq(testDomain),
            eq(testLevel),
            any(),
            any(),
            any(),
            any(),
            any()
        )

        val timestamp = testTimestamp
        whenever(deserializationService.getTimestamp(registerRequest)).thenReturn(timestamp)
        whenever(machineService.getMachineAddress()).thenReturn(machineAddress)

        val parentPrefix = testDomain.dropLast(MAX_LEVEL - branchLevel)
        val charIndex = branchLevel + 1
        val lastChar = testDomain[charIndex]

        whenever(trieNodeService.createNewChild(
            eq(parentPrefix),
            eq(lastChar),
            eq(listOf(machineAddress)),
            eq(timestamp)
        )).thenReturn(true)

        doReturn(true).whenever(trieNodeService).saveTrieNode(any(), any())
        doNothing().whenever(trieNodeService).addReplica(any(), eq(testAddress))

        val prefix = testDomain.take(testLevel)
        whenever(trieNodeService.getTrieNode(prefix)).thenReturn(null)

        // When
        val result = registerService.register(registerRequest)

        // Then
        assertEquals(ResponseStatus.SUCCESS, result.status)
        verify(trieNodeService).createNewChild(
            eq(parentPrefix),
            eq(lastChar),
            eq(listOf(machineAddress)),
            eq(timestamp)
        )
        verify(trieNodeService, times(5)).saveTrieNode(any(), any())
        verify(trieNodeService, times(5)).addReplica(any(), eq(testAddress))
    }

    @Test
    fun `register should handle error response from iterateOverLevels`() {
        // Given
        doAnswer { invocation ->
            val returnOnExceeded = invocation.getArgument<() -> RegisterResponse>(2)
            returnOnExceeded.invoke()
        }.whenever(requestProcesserUtils).iterateOverLevels(
            eq(testDomain),
            eq(testLevel),
            any(),
            any(),
            any(),
            any(),
            any()
        )

        val prefix = testDomain.take(testLevel)
        whenever(trieNodeService.getTrieNode(prefix)).thenReturn(null)

        // When
        val result = registerService.register(registerRequest)

        // Then
        assertEquals(ResponseStatus.ERROR, result.status)
    }

    @Test
    fun `register should handle not my node response`() {
        // Given
        doAnswer { invocation ->
            val returnOnElse = invocation.getArgument<() -> RegisterResponse>(6)
            returnOnElse.invoke()
        }.whenever(requestProcesserUtils).iterateOverLevels(
            eq(testDomain),
            eq(testLevel),
            any(),
            any(),
            any(),
            any(),
            any()
        )

        val prefix = testDomain.take(testLevel)
        whenever(trieNodeService.getTrieNode(prefix)).thenReturn(null)

        // When
        val result = registerService.register(registerRequest)

        // Then
        assertEquals(ResponseStatus.NOT_MY_NODE, result.status)
    }

    @Test
    fun `register should handle branch creation recursively up to max level`() {
        // Given
        val startLevel = 1
        val machineAddress = "192.168.1.100:8080"

        doAnswer { invocation ->
            val returnOnNotExistingChild = invocation.getArgument<(level: Int) -> RegisterResponse>(4)
            returnOnNotExistingChild.invoke(startLevel)
        }.whenever(requestProcesserUtils).iterateOverLevels(
            eq(testDomain),
            eq(testLevel),
            any(),
            any(),
            any(),
            any(),
            any()
        )

        val timestamp = testTimestamp
        whenever(deserializationService.getTimestamp(registerRequest)).thenReturn(timestamp)
        whenever(machineService.getMachineAddress()).thenReturn(machineAddress)

        for (level in startLevel until MAX_LEVEL) {
            val parentPrefix = testDomain.dropLast(MAX_LEVEL - level)
            val charIndex = level + 1
            val lastChar = testDomain[charIndex]

            whenever(trieNodeService.createNewChild(
                eq(parentPrefix),
                eq(lastChar),
                eq(listOf(machineAddress)),
                eq(timestamp)
            )).thenReturn(true)
        }

        doReturn(true).whenever(trieNodeService).saveTrieNode(any(), any())
        doNothing().whenever(trieNodeService).addReplica(any(), eq(testAddress))

        val parentPrefix = testDomain.dropLast(1)
        val lastChar = testDomain.last()
        whenever(trieNodeService.createNewChild(
            parentPrefix,
            lastChar,
            listOf(testAddress),
            timestamp
        )).thenReturn(true)

        val prefix = testDomain.take(testLevel)
        whenever(trieNodeService.getTrieNode(prefix)).thenReturn(null)

        // When
        val result = registerService.register(registerRequest)

        // Then
        assertEquals(ResponseStatus.SUCCESS, result.status)

        val expectedInvocations = (MAX_LEVEL - startLevel) + 1
        verify(trieNodeService, times(expectedInvocations)).createNewChild(any(), any(), any(), any())
        verify(trieNodeService, times(MAX_LEVEL - startLevel)).saveTrieNode(any(), any())
        verify(trieNodeService, times(MAX_LEVEL - startLevel)).addReplica(any(), eq(testAddress))
    }
}